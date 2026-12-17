package com.campus.barter.security;

import com.campus.barter.entity.Enums.UserStatus;
import com.campus.barter.entity.User;
import com.campus.barter.repository.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String REFRESHED_TOKEN_HEADER = "X-Refreshed-Token";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            Optional<Claims> claimsOpt = jwtService.parseClaims(token);
            if (claimsOpt.isPresent()) {
                Claims claims = claimsOpt.get();
                String type = claims.get("typ", String.class);
                String jti = claims.getId();
                if ("access".equals(type) && !jwtService.isRevoked(jti)) {
                    Number uidNum = claims.get("uid", Number.class);
                    if (uidNum != null) {
                        Optional<User> userOpt = userRepository.findById(uidNum.longValue());
                        if (userOpt.isPresent() && userOpt.get().getStatus() == UserStatus.ACTIVE) {
                            User user = userOpt.get();
                            UserPrincipal principal = new UserPrincipal(
                                    user.getId(),
                                    user.getStudentNo(),
                                    user.getNickname(),
                                    user.getRole(),
                                    jti
                            );
                            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                    principal,
                                    null,
                                    principal.getAuthorities()
                            );
                            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(auth);

                            // JWT 免密续期：临近过期时在响应头静默签发新令牌
                            if (jwtService.shouldAutoRefresh(claims)) {
                                response.setHeader(REFRESHED_TOKEN_HEADER, jwtService.generateAccessToken(user));
                            }
                        }
                    }
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
