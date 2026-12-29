package com.olp.userservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;

/**
 * Dựng Authentication từ các header mà API Gateway đã gắn sau khi xác thực JWT.
 * Gateway luôn xóa các header X-Auth-* do client gửi lên rồi mới gắn lại, nên không thể giả mạo qua Gateway.
 * Request không có header sẽ bị Spring Security trả 401.
 */
public class GatewayAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER_USER_ID = "X-Auth-User-Id";
    public static final String HEADER_USERNAME = "X-Auth-Username";
    public static final String HEADER_ROLES = "X-Auth-Roles";
    /** Secret nội bộ do API Gateway gắn; request gọi thẳng vào service (không có secret) sẽ không được tin các header X-Auth-*. */
    public static final String HEADER_INTERNAL_SECRET = "X-Internal-Secret";

    private final String internalSecret;

    public GatewayAuthenticationFilter(String internalSecret) {
        this.internalSecret = internalSecret;
    }

    private boolean isTrusted(HttpServletRequest request) {
        String provided = request.getHeader(HEADER_INTERNAL_SECRET);
        return provided != null && internalSecret != null
                && MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                internalSecret.getBytes(StandardCharsets.UTF_8));
    }

    /** Chuẩn hóa về dạng ROLE_XXX (service nội bộ gửi "SERVICE", gateway gửi "ROLE_ADMIN"). */
    private static String normalize(String role) {
        String upper = role.trim().toUpperCase(java.util.Locale.ROOT);
        return upper.startsWith("ROLE_") ? upper : "ROLE_" + upper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!isTrusted(request)) {
            // Không đến từ Gateway/service nội bộ: bỏ qua header X-Auth-*, Spring Security sẽ trả 401
            chain.doFilter(request, response);
            return;
        }
        String userIdHeader = request.getHeader(HEADER_USER_ID);
        if (userIdHeader != null && !userIdHeader.isBlank()) {
            try {
                Long userId = Long.valueOf(userIdHeader.trim());
                String rolesHeader = request.getHeader(HEADER_ROLES);
                List<String> roles = (rolesHeader == null || rolesHeader.isBlank())
                        ? List.of()
                        : Arrays.stream(rolesHeader.split(",")).map(String::trim).filter(r -> !r.isEmpty())
                        .map(GatewayAuthenticationFilter::normalize).toList();
                AuthenticatedUser user = new AuthenticatedUser(userId, request.getHeader(HEADER_USERNAME), roles);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        user, null, roles.stream().map(SimpleGrantedAuthority::new).toList());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (NumberFormatException ignored) {
                // header sai định dạng -> coi như chưa xác thực
            }
        }
        chain.doFilter(request, response);
    }
}
