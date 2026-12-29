package com.olp.userservice.service.impl;

import com.olp.userservice.constant.Role;
import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.dto.request.RefreshToken;
import com.olp.userservice.dto.request.RegisterRequest;
import com.olp.userservice.dto.request.UserLogin;
import com.olp.userservice.dto.response.JWTResponse;
import com.olp.userservice.entity.User;
import com.olp.userservice.exception.AppException;
import com.olp.userservice.repository.RefreshTokenRepository;
import com.olp.userservice.repository.UserRepository;
import com.olp.userservice.security.jwt.JwtProvider;
import com.olp.userservice.security.principal.CustomUserDetail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Mock UserRepository users;
    @Mock RefreshTokenRepository refreshTokens;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private AuthServiceImpl service;
    private User alice;

    @BeforeEach
    void setUp() {
        JwtProvider jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "jwtSecret", "0123456789-0123456789-0123456789-01");
        ReflectionTestUtils.setField(jwtProvider, "jwtExpiration", 900_000L);
        ReflectionTestUtils.setField(jwtProvider, "jwtRefreshExpiration", 604_800_000L);

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(username ->
                users.findByUsername(username).map(CustomUserDetail::from)
                        .orElseThrow(() -> new UsernameNotFoundException(username)));
        provider.setPasswordEncoder(encoder);
        AuthenticationManager authenticationManager = new ProviderManager(provider);

        service = new AuthServiceImpl(authenticationManager, users, encoder, jwtProvider, refreshTokens, clock);

        alice = User.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .passwordHash(encoder.encode("Passw0rd1"))
                .fullName("Alice")
                .role(Role.STUDENT)
                .status(UserStatus.ACTIVE)
                .build();
        when(users.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(users.findByEmail("alice@example.com")).thenReturn(Optional.of(alice));
        when(users.findById(1L)).thenReturn(Optional.of(alice));
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(refreshTokens.save(any(com.olp.userservice.entity.RefreshToken.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    private static RegisterRequest register(String username, String email, Role role) {
        return RegisterRequest.builder().username(username).email(email).password("Passw0rd1")
                .fullName("Name").role(role).build();
    }

    private static UserLogin login(String username, String password) {
        return UserLogin.builder().username(username).password(password).build();
    }

    private static RefreshToken refresh(String token) {
        return RefreshToken.builder().refreshToken(token).build();
    }

    @Test
    void registerRejectsAdminRole() {
        assertThatThrownBy(() -> service.register(register("bob", "bob@example.com", Role.ADMIN)))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void registerDefaultsToStudentAndNormalizes() {
        var res = service.register(register("Bob", "Bob@Example.com", null));
        assertThat(res.getRole()).isEqualTo(Role.STUDENT);
        assertThat(res.getUsername()).isEqualTo("bob");
        assertThat(res.getEmail()).isEqualTo("bob@example.com");
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(users.existsByUsername("alice")).thenReturn(true);
        assertThatThrownBy(() -> service.register(register("alice", "x@example.com", null)))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void loginByUsernameOrEmailSucceeds() {
        JWTResponse t1 = service.login(login("alice", "Passw0rd1"));
        JWTResponse t2 = service.login(login("Alice@Example.com", "Passw0rd1"));
        assertThat(t1.getAccessToken()).isNotBlank();
        assertThat(t1.getRefreshToken()).isNotEqualTo(t2.getRefreshToken());
        assertThat(t1.getType()).isEqualTo("Bearer");
        assertThat(t1.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_STUDENT");
    }

    @Test
    void wrongPasswordAndUnknownUserGiveSameMessage() {
        AppException wrong = catchApp(() -> service.login(login("alice", "bad")));
        AppException unknown = catchApp(() -> service.login(login("ghost", "bad")));
        assertThat(wrong.getMessage()).isEqualTo(unknown.getMessage());
        assertThat(wrong.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void locksAccountAfterFiveFailures() {
        for (int i = 0; i < AuthServiceImpl.MAX_FAILED_ATTEMPTS; i++) {
            catchApp(() -> service.login(login("alice", "bad")));
        }
        assertThat(alice.getLockedUntil()).isEqualTo(NOW.plus(AuthServiceImpl.LOCK_DURATION));
        AppException locked = catchApp(() -> service.login(login("alice", "Passw0rd1")));
        assertThat(locked.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void lockedStatusCannotLogin() {
        alice.setStatus(UserStatus.LOCKED);
        AppException ex = catchApp(() -> service.login(login("alice", "Passw0rd1")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void lockedStatusWithWrongPasswordDoesNotRevealStatus() {
        alice.setStatus(UserStatus.LOCKED);
        AppException ex = catchApp(() -> service.login(login("alice", "bad")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refreshRotatesToken() {
        JWTResponse login = service.login(login("alice", "Passw0rd1"));
        com.olp.userservice.entity.RefreshToken stored =
                storedFor(login.getRefreshToken(), false, NOW.plusSeconds(3600));
        JWTResponse next = service.refreshToken(refresh(login.getRefreshToken()));
        assertThat(stored.isRevoked()).isTrue();
        assertThat(next.getRefreshToken()).isNotEqualTo(login.getRefreshToken());
    }

    @Test
    void reusingRevokedRefreshTokenRevokesAllSessions() {
        storedFor("stolen-token", true, NOW.plusSeconds(3600));
        assertThatThrownBy(() -> service.refreshToken(refresh("stolen-token"))).isInstanceOf(AppException.class);
        verify(refreshTokens).revokeAllByUserId(1L);
    }

    @Test
    void expiredRefreshTokenRejected() {
        storedFor("old", false, NOW.minusSeconds(1));
        AppException ex = catchApp(() -> service.refreshToken(refresh("old")));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(refreshTokens, never()).revokeAllByUserId(anyLong());
    }

    @Test
    void logoutOnlyRevokesOwnToken() {
        com.olp.userservice.entity.RefreshToken stored = storedFor("mine", false, NOW.plusSeconds(3600));
        service.revokeToken(2L, refresh("mine"));
        assertThat(stored.isRevoked()).isFalse();
        service.revokeToken(1L, refresh("mine"));
        assertThat(stored.isRevoked()).isTrue();
    }

    private com.olp.userservice.entity.RefreshToken storedFor(String raw, boolean revoked, Instant expiresAt) {
        com.olp.userservice.entity.RefreshToken t = com.olp.userservice.entity.RefreshToken.builder()
                .userId(1L)
                .tokenHash(JwtProvider.hash(raw))
                .revoked(revoked)
                .expiresAt(expiresAt)
                .build();
        when(refreshTokens.findByTokenHash(JwtProvider.hash(raw))).thenReturn(Optional.of(t));
        return t;
    }

    private static AppException catchApp(Runnable r) {
        try {
            r.run();
        } catch (AppException e) {
            return e;
        }
        throw new AssertionError("expected AppException");
    }
}
