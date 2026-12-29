package com.olp.common.web.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GatewayHeaderAuthenticationFilterTest {

    private static final String SECRET = "unit-test-secret";
    private final GatewayHeaderAuthenticationFilter filter = new GatewayHeaderAuthenticationFilter(SECRET);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private Authentication run(MockHttpServletRequest request) throws Exception {
        AtomicReference<Authentication> seen = new AtomicReference<>();
        FilterChain chain = (req, res) -> seen.set(SecurityContextHolder.getContext().getAuthentication());
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        return seen.get();
    }

    private MockHttpServletRequest request(String secret) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (secret != null) {
            request.addHeader(SecurityHeaders.INTERNAL_SECRET, secret);
        }
        request.addHeader(SecurityHeaders.USER_ID, "42");
        request.addHeader(SecurityHeaders.USERNAME, "alice");
        request.addHeader(SecurityHeaders.ROLES, "instructor, ROLE_STUDENT");
        return request;
    }

    @Test
    void authenticatesWhenSecretMatches() throws Exception {
        Authentication auth = run(request(SECRET));

        assertThat(auth).isNotNull();
        AuthenticatedUser user = (AuthenticatedUser) auth.getPrincipal();
        assertThat(user.id()).isEqualTo(42L);
        assertThat(user.username()).isEqualTo("alice");
        assertThat(user.roles()).containsExactlyInAnyOrder("INSTRUCTOR", "STUDENT");
        assertThat(auth.getAuthorities()).extracting(Object::toString)
                .containsExactlyInAnyOrder("ROLE_INSTRUCTOR", "ROLE_STUDENT");
    }

    @Test
    void ignoresHeadersWhenSecretMissing() throws Exception {
        assertThat(run(request(null))).isNull();
    }

    @Test
    void ignoresHeadersWhenSecretWrong() throws Exception {
        assertThat(run(request("wrong-secret"))).isNull();
    }

    @Test
    void ignoresRequestWithoutUserId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SecurityHeaders.INTERNAL_SECRET, SECRET);
        request.addHeader(SecurityHeaders.ROLES, "ADMIN");

        assertThat(run(request)).isNull();
    }

    @Test
    void ignoresNonNumericUserId() throws Exception {
        MockHttpServletRequest request = request(SECRET);
        request.removeHeader(SecurityHeaders.USER_ID);
        request.addHeader(SecurityHeaders.USER_ID, "abc");

        assertThat(run(request)).isNull();
    }

    @Test
    void rejectsBlankSecretAtConstruction() {
        assertThatThrownBy(() -> new GatewayHeaderAuthenticationFilter(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
