package com.olp.userservice.config;

import com.olp.userservice.constant.Role;
import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.entity.User;
import com.olp.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

/**
 * Tạo sẵn tài khoản ADMIN lần đầu chạy (từ biến môi trường ADMIN_*). Để trống ADMIN_PASSWORD thì không tạo.
 * Không bao giờ ghi mật khẩu ra log.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Value("${app.admin.username:admin}")
    private String adminUsername;
    @Value("${app.admin.password:}")
    private String adminPassword;
    @Value("${app.admin.email:admin@olp.local}")
    private String adminEmail;
    @Value("${app.admin.full-name:System Administrator}")
    private String adminFullName;

    @Override
    public void run(String... args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            log.info("ADMIN_PASSWORD chưa đặt: bỏ qua tạo tài khoản admin ban đầu");
            return;
        }
        String username = adminUsername.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(username)) {
            return;
        }
        Instant now = clock.instant();
        userRepository.save(User.builder()
                .username(username)
                .email(adminEmail.trim().toLowerCase(Locale.ROOT))
                .passwordHash(passwordEncoder.encode(adminPassword))
                .fullName(adminFullName)
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .createdAt(now)
                .updatedAt(now)
                .build());
        log.info("Đã tạo tài khoản quản trị ban đầu '{}'", username);
    }
}
