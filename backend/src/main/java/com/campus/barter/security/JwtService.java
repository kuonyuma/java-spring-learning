package com.campus.barter.security;

import com.campus.barter.entity.RevokedToken;
import com.campus.barter.entity.User;
import com.campus.barter.repository.RevokedTokenRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expirationMinutes;
    private final long refreshThresholdMinutes;
    private final long refreshExpirationDays;
    private final RevokedTokenRepository revokedTokenRepository;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-minutes:120}") long expirationMinutes,
            @Value("${app.jwt.refresh-threshold-minutes:40}") long refreshThresholdMinutes,
            @Value("${app.jwt.refresh-expiration-days:7}") long refreshExpirationDays,
            RevokedTokenRepository revokedTokenRepository
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
        this.refreshThresholdMinutes = refreshThresholdMinutes;
        this.refreshExpirationDays = refreshExpirationDays;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(expirationMinutes * 60);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getStudentNo())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .claim("typ", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(secretKey)
                .compact();
    }

    public String generateRefreshToken(User user) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(refreshExpirationDays * 86400);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getStudentNo())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .claim("typ", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(secretKey)
                .compact();
    }

    public Optional<Claims> parseClaims(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public boolean isRevoked(String jti) {
        return jti != null && revokedTokenRepository.existsById(jti);
    }

    public boolean shouldAutoRefresh(Claims claims) {
        Date exp = claims.getExpiration();
        if (exp == null) {
            return false;
        }
        long remainingMillis = exp.getTime() - System.currentTimeMillis();
        return remainingMillis > 0 && remainingMillis <= refreshThresholdMinutes * 60_000L;
    }

    @Transactional
    public void revokeToken(String token) {
        parseClaims(token).ifPresent(claims -> {
            String jti = claims.getId();
            Date exp = claims.getExpiration();
            if (jti != null && exp != null) {
                LocalDateTime expiresAt = LocalDateTime.ofInstant(exp.toInstant(), ZoneId.systemDefault());
                revokedTokenRepository.save(new RevokedToken(jti, expiresAt));
            }
        });
    }

    @Transactional
    public void purgeExpiredRevokedTokens() {
        revokedTokenRepository.deleteByExpiresAtBefore(LocalDateTime.now());
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }
}
