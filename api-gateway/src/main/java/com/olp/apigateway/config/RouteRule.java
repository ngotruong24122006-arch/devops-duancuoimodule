package com.olp.apigateway.config;

import org.springframework.util.AntPathMatcher;

import java.util.List;
import java.util.Set;

/**
 * Một quy tắc truy cập: (mẫu đường dẫn, các method, các role được phép).
 * methods rỗng = mọi method; requiredRoles rỗng = chỉ cần đăng nhập.
 */
public class RouteRule {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private final String pathPattern;
    private final Set<String> methods;
    private final Set<String> requiredRoles;

    public RouteRule(String pathPattern, Set<String> methods, Set<String> requiredRoles) {
        this.pathPattern = pathPattern;
        this.methods = methods;
        this.requiredRoles = requiredRoles;
    }

    public boolean matches(String path, String method) {
        return (methods.isEmpty() || methods.contains(method)) && MATCHER.match(pathPattern, path);
    }

    /** @param userRoles ví dụ ["ROLE_ADMIN"] */
    public boolean isAuthorized(List<String> userRoles) {
        if (requiredRoles.isEmpty()) {
            return true;
        }
        return userRoles != null && userRoles.stream().anyMatch(requiredRoles::contains);
    }
}
