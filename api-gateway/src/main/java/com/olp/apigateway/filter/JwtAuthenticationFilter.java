package com.olp.apigateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.apigateway.config.RouteValidator;
import com.olp.apigateway.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cổng xác thực + phân quyền duy nhất của hệ thống:
 * 1) Xóa mọi header X-Auth-* / X-Internal-Secret do client gửi (chống giả mạo), gắn lại X-Internal-Secret.
 * 2) Route công khai: cho qua (nếu có token hợp lệ vẫn gắn danh tính, để service biết ai đang xem).
 * 3) Route còn lại: bắt buộc JWT hợp lệ và đúng role, rồi gắn X-Auth-User-Id / Username / Roles.
 * Không bao giờ ghi token ra log.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    public static final String HEADER_USER_ID = "X-Auth-User-Id";
    public static final String HEADER_USERNAME = "X-Auth-Username";
    public static final String HEADER_ROLES = "X-Auth-Roles";
    public static final String HEADER_INTERNAL_SECRET = "X-Internal-Secret";
    private static final String BEARER = "Bearer ";

    private final RouteValidator routeValidator;
    private final JwtUtils jwtUtils;
    private final ObjectMapper objectMapper;

    @Value("${internal.secret}")
    private String internalSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange);
        }

        String path = request.getPath().value();
        String method = request.getMethod().name();
        String token = extractToken(request);
        boolean tokenValid = token != null && jwtUtils.validateToken(token);

        if (routeValidator.isSecured.test(request)) {
            if (token == null) {
                return onError(exchange, "Thiếu token xác thực", HttpStatus.UNAUTHORIZED);
            }
            if (!tokenValid) {
                return onError(exchange, "Token không hợp lệ hoặc đã hết hạn", HttpStatus.UNAUTHORIZED);
            }
            List<String> roles = jwtUtils.extractRoles(token);
            if (!routeValidator.isAuthorized(path, method, roles)) {
                return onError(exchange, "Bạn không có quyền truy cập tài nguyên này", HttpStatus.FORBIDDEN);
            }
        }

        ServerHttpRequest mutated = request.mutate().headers(headers -> {
            headers.remove(HEADER_USER_ID);
            headers.remove(HEADER_USERNAME);
            headers.remove(HEADER_ROLES);
            headers.remove(HEADER_INTERNAL_SECRET);
            headers.remove(HttpHeaders.AUTHORIZATION);
            headers.set(HEADER_INTERNAL_SECRET, internalSecret);
            if (tokenValid) {
                headers.set(HEADER_USER_ID, String.valueOf(jwtUtils.extractUserId(token)));
                headers.set(HEADER_USERNAME, jwtUtils.extractUsername(token));
                headers.set(HEADER_ROLES, String.join(",", jwtUtils.extractRoles(token)));
            }
        }).build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private String extractToken(ServerHttpRequest request) {
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            String token = authorization.substring(BEARER.length()).trim();
            return token.isEmpty() ? null : token;
        }
        return null;
    }

    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus status) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        if (status == HttpStatus.UNAUTHORIZED) {
            response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        Map<String, Object> errors = new LinkedHashMap<>();
        errors.put("timestamp", LocalDateTime.now().toString());
        errors.put("errors", message);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("message", message);
        body.put("data", null);
        body.put("errors", errors);
        body.put("status", status.name());
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (Exception e) {
            bytes = ("{\"success\":false,\"message\":\"" + status.name() + "\"}").getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    /** Chạy trước các filter của route nhưng sau CorrelationIdGlobalFilter (-200). */
    @Override
    public int getOrder() {
        return -1;
    }
}
