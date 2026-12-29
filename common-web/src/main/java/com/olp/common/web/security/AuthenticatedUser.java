package com.olp.common.web.security;

import com.olp.common.web.exception.AppException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

/** Người dùng đã được gateway xác thực. */
public record AuthenticatedUser(Long id, String username, Set<String> roles) {

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public static Optional<AuthenticatedUser> currentOptional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public static AuthenticatedUser current() {
        return currentOptional().orElseThrow(() -> AppException.unauthorized("Chưa xác thực"));
    }
}
