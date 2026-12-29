package com.olp.userservice.service.impl;

import com.olp.common.web.api.PageResponse;
import com.olp.userservice.constant.Role;
import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.dto.request.ChangePasswordRequest;
import com.olp.userservice.dto.request.CreateUserRequest;
import com.olp.userservice.dto.request.UpdateProfileRequest;
import com.olp.userservice.dto.response.UserContactResponse;
import com.olp.userservice.dto.response.UserResponse;
import com.olp.userservice.entity.User;
import com.olp.userservice.exception.AppException;
import com.olp.userservice.repository.UserRepository;
import com.olp.userservice.service.AuthService;
import com.olp.userservice.service.UserService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return UserResponse.from(find(id));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest request) {
        User user = find(id);
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        user.setAvatarUrl(request.getAvatarUrl());
        user.setUpdatedAt(clock.instant());
        return UserResponse.from(userRepository.save(user));
    }

    /** Đổi mật khẩu xong thì mọi refresh token bị thu hồi, buộc đăng nhập lại ở thiết bị khác. */
    @Override
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request) {
        User user = find(id);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw AppException.badRequest("Mật khẩu hiện tại không đúng");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw AppException.badRequest("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(clock.instant());
        userRepository.save(user);
        authService.revokeAllSessions(id);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(String q, Role role, UserStatus status, int page, int size) {
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (pattern != null) {
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("fullName")), pattern)));
            }
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(userRepository.findAll(spec, pageable), UserResponse::from);
    }

    @Override
    @Transactional
    public UserResponse create(CreateUserRequest request) {
        return UserResponse.from(authService.createUser(request.getUsername(), request.getEmail(),
                request.getPassword(), request.getFullName(), request.getPhone(), request.getRole()));
    }

    @Override
    @Transactional
    public UserResponse updateRole(Long actorId, Long id, Role role) {
        if (actorId.equals(id)) {
            throw AppException.badRequest("Không thể tự đổi vai trò của chính mình");
        }
        User user = find(id);
        user.setRole(role);
        user.setUpdatedAt(clock.instant());
        authService.revokeAllSessions(id);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateStatus(Long actorId, Long id, UserStatus status) {
        if (actorId.equals(id)) {
            throw AppException.badRequest("Không thể tự khóa tài khoản của chính mình");
        }
        User user = find(id);
        user.setStatus(status);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setUpdatedAt(clock.instant());
        if (status == UserStatus.LOCKED) {
            authService.revokeAllSessions(id);
        }
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserContactResponse contact(Long id) {
        User user = find(id);
        return UserContactResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();
    }

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng id=" + id));
    }
}
