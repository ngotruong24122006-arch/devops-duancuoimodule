package com.olp.apigateway.config;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Bảng phân quyền tập trung ở gateway:
 * - openApiEndpoints: không cần token (đăng nhập/đăng ký, xem danh mục và khóa học, health).
 * - AUTHORIZATION_RULES: quy tắc khớp đầu tiên được áp dụng; đường dẫn không khớp quy tắc nào bị từ chối (403).
 * Đường dẫn có tiền tố service-id, ví dụ /user-service/api/auth/login.
 */
@Component
public class RouteValidator {

    private static final String USER = "/user-service/api";
    private static final String COURSE = "/course-service/api";
    private static final String ENROLLMENT = "/enrollment-service/api";
    private static final String PROGRESS = "/learning-progress-service/api";
    private static final String ASSESSMENT = "/assessment-service/api";
    private static final String NOTIFICATION = "/notification-service/api";

    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_INSTRUCTOR = "ROLE_INSTRUCTOR";
    private static final String ROLE_STUDENT = "ROLE_STUDENT";

    public static final List<RouteRule> openApiEndpoints = List.of(
            rule(USER + "/auth/register", "POST"),
            rule(USER + "/auth/login", "POST"),
            rule(USER + "/auth/refresh", "POST"),
            rule("/actuator/health", null),
            rule("/actuator/health/**", null),
            rule(COURSE + "/categories", "GET"),
            rule(COURSE + "/categories/{id:\\d+}", "GET"),
            rule(COURSE + "/courses", "GET"),
            rule(COURSE + "/courses/{id:\\d+}", "GET"),
            rule(COURSE + "/courses/{id:\\d+}/curriculum", "GET")
    );

    private static final List<RouteRule> AUTHORIZATION_RULES = List.of(
            // ---- Xác thực / người dùng ----
            rule(USER + "/auth/logout", "POST"),
            rule(USER + "/users/me/**", null),
            rule(USER + "/users/**", null, ROLE_ADMIN),

            // ---- Danh mục ----
            rule(COURSE + "/categories/**", null, ROLE_ADMIN),

            // ---- Khóa học / chương / bài học / tài liệu ----
            rule(COURSE + "/courses/mine", "GET", ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(COURSE + "/lessons/**", "GET"),
            rule(COURSE + "/materials/**", "GET"),
            rule(COURSE + "/courses/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(COURSE + "/sections/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(COURSE + "/lessons/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(COURSE + "/materials/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),

            // ---- Ghi danh ----
            rule(ENROLLMENT + "/enrollments/course/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(ENROLLMENT + "/enrollments/**", null, ROLE_STUDENT),

            // ---- Tiến độ học tập ----
            rule(PROGRESS + "/progress/**", null, ROLE_STUDENT),

            // ---- Bài kiểm tra ----
            rule(ASSESSMENT + "/assessments/{id:\\d+}/attempts", "POST", ROLE_STUDENT),
            rule(ASSESSMENT + "/assessments/{id:\\d+}/results", "GET", ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(ASSESSMENT + "/assessments/**", "GET"),
            rule(ASSESSMENT + "/assessments/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(ASSESSMENT + "/questions/**", null, ROLE_INSTRUCTOR, ROLE_ADMIN),
            rule(ASSESSMENT + "/attempts/**", null, ROLE_STUDENT),

            // ---- Thông báo ----
            rule(NOTIFICATION + "/notifications/**", null)
    );

    /** true nếu request cần JWT. */
    public final Predicate<ServerHttpRequest> isSecured = request -> {
        String path = request.getPath().value();
        String method = request.getMethod().name();
        return openApiEndpoints.stream().noneMatch(rule -> rule.matches(path, method));
    };

    /** Quy tắc khớp đầu tiên quyết định; không có quy tắc nào khớp thì từ chối (deny by default). */
    public boolean isAuthorized(String path, String method, List<String> roles) {
        for (RouteRule rule : AUTHORIZATION_RULES) {
            if (rule.matches(path, method)) {
                return rule.isAuthorized(roles);
            }
        }
        return false;
    }

    private static RouteRule rule(String pattern, String method, String... roles) {
        return new RouteRule(pattern, method == null ? Set.of() : Set.of(method), Set.of(roles));
    }
}
