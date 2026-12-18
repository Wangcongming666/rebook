package com.rednote.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户上下文工具类
 */
public final class SecurityContextHolderUtil {
    private SecurityContextHolderUtil() {}

    public record AuthPrincipal(Long userId, String username, String role) {}

    public static AuthPrincipal currentOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthPrincipal principal) {
            return principal;
        }
        return null;
    }

    public static AuthPrincipal requireCurrent() {
        AuthPrincipal principal = currentOrNull();
        if (principal == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return principal;
    }

    public static Long currentUserId() {
        return requireCurrent().userId();
    }

    public static String currentRole() {
        return requireCurrent().role();
    }
}
