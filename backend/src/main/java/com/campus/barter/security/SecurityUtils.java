package com.campus.barter.security;

import com.campus.barter.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UserPrincipal> currentPrincipalOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            return Optional.empty();
        }
        return Optional.of(principal);
    }

    public static UserPrincipal requireCurrentUser() {
        return currentPrincipalOptional()
                .orElseThrow(() -> new BusinessException(401, "请先登录后再操作"));
    }

    public static Long requireCurrentUserId() {
        return requireCurrentUser().getId();
    }

    public static Long currentUserIdOrNull() {
        return currentPrincipalOptional().map(UserPrincipal::getId).orElse(null);
    }
}
