package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.dto.AuthDtos.*;
import com.campus.barter.entity.Enums.Role;
import com.campus.barter.entity.Enums.UserStatus;
import com.campus.barter.entity.User;
import com.campus.barter.repository.UserRepository;
import com.campus.barter.security.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserService userService;
    private final CreditService creditService;
    private final SystemConfigService configService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserService userService,
            CreditService creditService,
            SystemConfigService configService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userService = userService;
        this.creditService = creditService;
        this.configService = configService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String studentNo = req.studentNo().trim();
        if (userRepository.existsByStudentNo(studentNo)) {
            throw new BusinessException("该学号已注册，请直接登录");
        }

        int initialCredit = configService.getInt(SystemConfigService.KEY_INITIAL_CREDIT, 100);
        User user = new User();
        user.setStudentNo(studentNo);
        user.setNickname(req.nickname().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone() == null ? null : req.phone().trim());
        user.setContactInfo(req.contactInfo() == null ? null : req.contactInfo().trim());
        user.setCampus(req.campus() == null || req.campus().isBlank() ? "主校区" : req.campus().trim());
        user.setRole(Role.STUDENT);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreditScore(initialCredit);
        user = userRepository.save(user);

        creditService.recordInitialCredit(user, initialCredit);
        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByStudentNo(req.studentNo().trim())
                .orElseThrow(() -> new BusinessException(401, "学号或密码错误"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BusinessException(401, "学号或密码错误");
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            String reason = user.getDisableReason();
            throw new BusinessException(403, "账号已被禁用" + (reason != null && !reason.isBlank() ? "：" + reason : ""));
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest req) {
        Claims claims = jwtService.parseClaims(req.refreshToken())
                .orElseThrow(() -> new BusinessException(401, "刷新令牌无效或已过期，请重新登录"));
        if (!"refresh".equals(claims.get("typ", String.class))) {
            throw new BusinessException(401, "令牌类型错误");
        }
        if (jwtService.isRevoked(claims.getId())) {
            throw new BusinessException(401, "刷新令牌已失效，请重新登录");
        }
        Number uid = claims.get("uid", Number.class);
        User user = userRepository.findById(uid.longValue())
                .orElseThrow(() -> new BusinessException(401, "用户不存在"));
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BusinessException(403, "账号已被禁用");
        }
        // Rotate refresh token to prevent replay
        jwtService.revokeToken(req.refreshToken());
        return issueTokens(user);
    }

    @Transactional
    public void logout(String bearerHeader, LogoutRequest req) {
        if (bearerHeader != null && bearerHeader.startsWith("Bearer ")) {
            jwtService.revokeToken(bearerHeader.substring(7).trim());
        }
        if (req != null && req.refreshToken() != null && !req.refreshToken().isBlank()) {
            jwtService.revokeToken(req.refreshToken().trim());
        }
    }

    private AuthResponse issueTokens(User user) {
        String access = jwtService.generateAccessToken(user);
        String refresh = jwtService.generateRefreshToken(user);
        return new AuthResponse(access, refresh, jwtService.getExpirationSeconds(), userService.toProfile(user));
    }
}
