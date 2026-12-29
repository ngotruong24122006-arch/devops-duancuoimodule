package com.olp.common.web.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Dựng Authentication từ header do gateway gửi, NHƯNG chỉ khi {@code X-Internal-Secret} khớp.
 * Gọi thẳng vào service (bỏ qua gateway) hoặc giả mạo header đều không có secret nên không được xác thực.
 * Không khai báo thành bean: tạo bằng {@code new} trong SecurityConfig của service.
 */
public class GatewayHeaderAuthenticationFilter extends OncePerRequestFilter {

    private final byte[] expectedSecret;

    public GatewayHeaderAuthenticationFilter(String internalSecret) {
        if (internalSecret == null || internalSecret.isBlank()) {
            throw new IllegalArgumentException("internal secret must not be blank");
        }
        this.expectedSecret = internalSecret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isTrusted(request)) {
            Long userId = parseId(request.getHeader(SecurityHeaders.USER_ID));
            if (userId != null) {
                Set<String> roles = parseRoles(request.getHeader(SecurityHeaders.ROLES));
                List<GrantedAuthority> authorities = roles.stream()
                        .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                        .toList();
                AuthenticatedUser principal =
                        new AuthenticatedUser(userId, request.getHeader(SecurityHeaders.USERNAME), roles);
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, authorities));
                SecurityContextHolder.setContext(context);
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isTrusted(HttpServletRequest request) {
        String provided = request.getHeader(SecurityHeaders.INTERNAL_SECRET);
        return provided != null
                && MessageDigest.isEqual(expectedSecret, provided.getBytes(StandardCharsets.UTF_8));
    }

    private static Long parseId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Set<String> parseRoles(String value) {
        Set<String> roles = new LinkedHashSet<>();
        if (value != null) {
            Arrays.stream(value.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(String::toUpperCase)
                    .map(r -> r.startsWith("ROLE_") ? r.substring(5) : r)
                    .forEach(roles::add);
        }
        return roles;
    }
}
