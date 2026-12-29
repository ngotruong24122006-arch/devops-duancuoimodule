package com.olp.apigateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RouteValidatorTest {

    private final RouteValidator validator = new RouteValidator();

    private static final List<String> ADMIN = List.of("ROLE_ADMIN");
    private static final List<String> INSTRUCTOR = List.of("ROLE_INSTRUCTOR");
    private static final List<String> STUDENT = List.of("ROLE_STUDENT");

    private boolean secured(HttpMethod method, String path) {
        return validator.isSecured.test(MockServerHttpRequest.method(method, path).build());
    }

    @Test
    void loginRegisterRefreshAreOpenButOnlyForPost() {
        assertThat(secured(HttpMethod.POST, "/user-service/api/auth/login")).isFalse();
        assertThat(secured(HttpMethod.POST, "/user-service/api/auth/register")).isFalse();
        assertThat(secured(HttpMethod.POST, "/user-service/api/auth/refresh")).isFalse();
        assertThat(secured(HttpMethod.GET, "/user-service/api/auth/login")).isTrue();
        assertThat(secured(HttpMethod.POST, "/user-service/api/auth/logout")).isTrue();
    }

    @Test
    void catalogReadsAreOpenButMineAndWritesAreNot() {
        assertThat(secured(HttpMethod.GET, "/course-service/api/courses")).isFalse();
        assertThat(secured(HttpMethod.GET, "/course-service/api/courses/12")).isFalse();
        assertThat(secured(HttpMethod.GET, "/course-service/api/courses/12/curriculum")).isFalse();
        assertThat(secured(HttpMethod.GET, "/course-service/api/categories")).isFalse();
        assertThat(secured(HttpMethod.GET, "/course-service/api/courses/mine")).isTrue();
        assertThat(secured(HttpMethod.POST, "/course-service/api/courses")).isTrue();
        assertThat(secured(HttpMethod.GET, "/actuator/health")).isFalse();
        assertThat(secured(HttpMethod.GET, "/actuator/prometheus")).isTrue();
    }

    @Test
    void userAdminRoutesNeedAdmin() {
        assertThat(validator.isAuthorized("/user-service/api/users", "GET", ADMIN)).isTrue();
        assertThat(validator.isAuthorized("/user-service/api/users", "GET", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/user-service/api/users/5/role", "PUT", INSTRUCTOR)).isFalse();
        assertThat(validator.isAuthorized("/user-service/api/users/me", "GET", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/user-service/api/users/me/password", "PUT", INSTRUCTOR)).isTrue();
        assertThat(validator.isAuthorized("/user-service/api/auth/logout", "POST", STUDENT)).isTrue();
    }

    @Test
    void courseManagementNeedsInstructorOrAdmin() {
        assertThat(validator.isAuthorized("/course-service/api/courses", "POST", INSTRUCTOR)).isTrue();
        assertThat(validator.isAuthorized("/course-service/api/courses", "POST", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/course-service/api/courses/mine", "GET", INSTRUCTOR)).isTrue();
        assertThat(validator.isAuthorized("/course-service/api/courses/mine", "GET", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/course-service/api/lessons/3", "GET", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/course-service/api/lessons/3", "PUT", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/course-service/api/categories", "POST", INSTRUCTOR)).isFalse();
        assertThat(validator.isAuthorized("/course-service/api/categories", "POST", ADMIN)).isTrue();
    }

    @Test
    void enrollmentProgressAssessmentRules() {
        assertThat(validator.isAuthorized("/enrollment-service/api/enrollments", "POST", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/enrollment-service/api/enrollments", "POST", INSTRUCTOR)).isFalse();
        assertThat(validator.isAuthorized("/enrollment-service/api/enrollments/course/4", "GET", INSTRUCTOR)).isTrue();
        assertThat(validator.isAuthorized("/enrollment-service/api/enrollments/course/4", "GET", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/learning-progress-service/api/progress/courses/4", "GET", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/learning-progress-service/api/progress/courses/4", "GET", INSTRUCTOR)).isFalse();
        assertThat(validator.isAuthorized("/assessment-service/api/assessments/7/attempts", "POST", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/assessment-service/api/assessments/7/attempts", "POST", INSTRUCTOR)).isFalse();
        assertThat(validator.isAuthorized("/assessment-service/api/assessments/7/results", "GET", INSTRUCTOR)).isTrue();
        assertThat(validator.isAuthorized("/assessment-service/api/assessments/7/results", "GET", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/assessment-service/api/assessments/7", "GET", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/assessment-service/api/questions/9", "PUT", STUDENT)).isFalse();
        assertThat(validator.isAuthorized("/assessment-service/api/attempts/2", "GET", STUDENT)).isTrue();
        assertThat(validator.isAuthorized("/notification-service/api/notifications", "GET", STUDENT)).isTrue();
    }

    @Test
    void unknownAndInternalPathsAreDeniedByDefault() {
        assertThat(validator.isAuthorized("/user-service/internal/users/1/contact", "GET", ADMIN)).isFalse();
        assertThat(validator.isAuthorized("/user-service/actuator/env", "GET", ADMIN)).isFalse();
        assertThat(validator.isAuthorized("/unknown-service/api/x", "GET", ADMIN)).isFalse();
        assertThat(validator.isAuthorized("/user-service/api/users", "GET", List.of())).isFalse();
    }
}
