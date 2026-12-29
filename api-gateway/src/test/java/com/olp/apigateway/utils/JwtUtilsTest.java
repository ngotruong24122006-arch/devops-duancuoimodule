package com.olp.apigateway.utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilsTest {

    private static final String SECRET = "0123456789-0123456789-0123456789-01";
    private final SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils();
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", SECRET);
    }

    private String token(SecretKey signingKey, long ttlMillis, Map<String, Object> claims) {
        return Jwts.builder()
                .claims(claims)
                .subject("alice")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(signingKey)
                .compact();
    }

    @Test
    void validTokenExposesIdentity() {
        String t = token(key, 60_000, Map.of("userId", 7, "roles", List.of("ROLE_STUDENT")));
        assertThat(jwtUtils.validateToken(t)).isTrue();
        assertThat(jwtUtils.extractUserId(t)).isEqualTo(7L);
        assertThat(jwtUtils.extractUsername(t)).isEqualTo("alice");
        assertThat(jwtUtils.extractRoles(t)).containsExactly("ROLE_STUDENT");
    }

    @Test
    void expiredWrongSignatureAndMissingClaimAreRejected() {
        assertThat(jwtUtils.validateToken(token(key, -1_000, Map.of("userId", 7)))).isFalse();
        SecretKey other = Keys.hmacShaKeyFor("another-secret-another-secret-another".getBytes(StandardCharsets.UTF_8));
        assertThat(jwtUtils.validateToken(token(other, 60_000, Map.of("userId", 7)))).isFalse();
        assertThat(jwtUtils.validateToken(token(key, 60_000, Map.of("roles", List.of("ROLE_ADMIN"))))).isFalse();
        assertThat(jwtUtils.validateToken("not-a-jwt")).isFalse();
    }
}
