package com.olp.userservice.service.impl;

import com.olp.userservice.constant.Role;
import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.dto.request.RegisterRequest;
import com.olp.userservice.dto.request.UserLogin;
import com.olp.userservice.dto.response.JWTResponse;
import com.olp.userservice.dto.response.UserResponse;
import com.olp.userservice.entity.RefreshToken;
import com.olp.userservice.entity.User;
import com.olp.userservice.exception.AppException;
import com.olp.userservice.repository.RefreshTokenRepository;
import com.olp.userservice.repository.UserRepository;
import com.olp.userservice.security.jwt.JwtProvider;
import com.olp.userservice.security.principal.CustomUserDetail;
import com.olp.userservice.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    /** Thông điệp chung cho mọi lỗi đăng nhập để không lộ tài khoản có tồn tại hay không. */
    static final String BAD_CREDENTIALS = "Sai tên đăng nhập hoặc mật khẩu";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        Role role = request.getRole() == null ? Role.STUDENT : request.getRole();
        if (role == Role.ADMIN) {
            throw AppException.badRequest("Không thể tự đăng ký vai trò ADMIN");
        }
        return UserResponse.from(createUser(request.getUsername(), request.getEmail(), request.getPassword(),
                request.getFullName(), request.getPhone(), role));
    }

    @Override
    @Transactional
    public User createUser(String username, String email, String rawPassword, String fullName, String phone,
                           Role role) {
        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw AppException.conflict("Tên đăng nhập đã được sử dụng");
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw AppException.conflict("Email đã được sử dụng");
        }
        Instant now = clock.instant();
        return userRepository.save(User.builder()
                .username(normalizedUsername)
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(fullName.trim())
                .phone(phone)
                .role(role)
                .status(UserStatus.ACTIVE)
                .createdAt(now)
                .updatedAt(now)
                .build());
    }

    /** noRollbackFor: bộ đếm đăng nhập sai phải được lưu ngay cả khi ném lỗi 401. */
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public JWTResponse login(UserLogin request) {
        String identifier = request.getUsername().trim().toLowerCase(Locale.ROOT);
        User user = (identifier.contains("@")
                ? userRepository.findByEmail(identifier)
                : userRepository.findByUsername(identifier))
                .orElseThrow(() -> AppException.unauthorized(BAD_CREDENTIALS));
        Instant now = clock.instant();
        if (user.isTemporarilyLocked(now)) {
            throw new AppException(HttpStatus.TOO_MANY_REQUESTS,
                    "Tài khoản tạm khóa do đăng nhập sai nhiều lần. Vui lòng thử lại sau");
        }
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getUsername(), request.getPassword()));
        } catch (AuthenticationException e) {
            registerFailure(user, now);
            throw AppException.unauthorized(BAD_CREDENTIALS);
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw AppException.forbidden("Tài khoản đã bị khóa");
        }
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        return issueTokens(user);
    }

    private void registerFailure(User user, Instant now) {
        int attempts = user.getFailedAttempts() + 1;
        user.setFailedAttempts(attempts);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(now.plus(LOCK_DURATION));
            user.setFailedAttempts(0);
            log.warn("Khóa tạm thời tài khoản userId={} do đăng nhập sai {} lần", user.getId(), MAX_FAILED_ATTEMPTS);
        }
        userRepository.save(user);
    }

    /**
     * Xoay vòng refresh token. Dùng lại token đã bị thu hồi = dấu hiệu bị đánh cắp
     * -> thu hồi toàn bộ phiên của người dùng.
     */
    @Override
    @Transactional(noRollbackFor = AppException.class)
    public JWTResponse refreshToken(com.olp.userservice.dto.request.RefreshToken request) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(JwtProvider.hash(request.getRefreshToken()))
                .orElseThrow(() -> AppException.unauthorized("Refresh token không hợp lệ"));
        if (stored.isRevoked()) {
            refreshTokenRepository.revokeAllByUserId(stored.getUserId());
            log.warn("Phát hiện dùng lại refresh token đã thu hồi, thu hồi mọi phiên của userId={}",
                    stored.getUserId());
            throw AppException.unauthorized("Refresh token không hợp lệ");
        }
        if (stored.getExpiresAt().isBefore(clock.instant())) {
            throw AppException.unauthorized("Refresh token đã hết hạn");
        }
        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> AppException.unauthorized("Refresh token không hợp lệ"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw AppException.forbidden("Tài khoản đã bị khóa");
        }
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokens(user);
    }

    @Override
    @Transactional
    public void revokeToken(Long userId, com.olp.userservice.dto.request.RefreshToken request) {
        refreshTokenRepository.findByTokenHash(JwtProvider.hash(request.getRefreshToken()))
                .filter(t -> t.getUserId().equals(userId))
                .ifPresent(t -> {
                    t.setRevoked(true);
                    refreshTokenRepository.save(t);
                });
    }

    @Override
    @Transactional
    public void revokeAllSessions(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    private JWTResponse issueTokens(User user) {
        CustomUserDetail userDetail = CustomUserDetail.from(user);
        String refresh = jwtProvider.newRefreshToken();
        Instant now = clock.instant();
        refreshTokenRepository.save(RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(JwtProvider.hash(refresh))
                .expiresAt(jwtProvider.refreshExpiry(now))
                .revoked(false)
                .createdAt(now)
                .build());
        return JWTResponse.builder()
                .id(user.getId())
                .username(userDetail.getUsername())
                .email(userDetail.getEmail())
                .enabled(user.getStatus() == UserStatus.ACTIVE)
                .authorities(userDetail.getAuthorities())
                .accessToken(jwtProvider.generateToken(userDetail))
                .refreshToken(refresh)
                .expiresIn(jwtProvider.getExpirationSeconds())
                .build();
    }
}
