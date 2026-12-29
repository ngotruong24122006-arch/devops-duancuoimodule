package com.olp.userservice.security;

import com.olp.userservice.exception.AppException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/**
 * Thông tin người dùng do API Gateway xác thực JWT rồi chuyển xuống qua header
 * X-Auth-User-Id / X-Auth-Username / X-Auth-Roles.
 */
public record AuthenticatedUser(Long id, String username, List<String> roles) {

    /** @param role tên role không có tiền tố, ví dụ "ADMIN" */
    public boolean hasRole(String role) {
        return roles != null && roles.contains("ROLE_" + role);
    }

    public static AuthenticatedUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw AppException.unauthorized("Chưa xác thực");
    }
}
