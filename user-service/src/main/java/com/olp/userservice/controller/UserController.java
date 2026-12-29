package com.olp.userservice.controller;

import com.olp.common.web.api.PageResponse;
import com.olp.userservice.constant.Role;
import com.olp.userservice.constant.UserStatus;
import com.olp.userservice.dto.request.ChangePasswordRequest;
import com.olp.userservice.dto.request.CreateUserRequest;
import com.olp.userservice.dto.request.UpdateProfileRequest;
import com.olp.userservice.dto.request.UpdateRoleRequest;
import com.olp.userservice.dto.request.UpdateStatusRequest;
import com.olp.userservice.dto.response.ApiResponse;
import com.olp.userservice.dto.response.UserResponse;
import com.olp.userservice.security.AuthenticatedUser;
import com.olp.userservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    // ---- bản thân ----
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ApiResponse.ok("Lấy thông tin tài khoản thành công",
                userService.getById(AuthenticatedUser.current().id()));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("Đã cập nhật hồ sơ",
                userService.updateProfile(AuthenticatedUser.current().id(), request));
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(AuthenticatedUser.current().id(), request);
        return ApiResponse.ok("Đã đổi mật khẩu", null);
    }

    // ---- quản trị (gateway đã chặn; @PreAuthorize là lớp phòng thủ thứ hai) ----
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok("Lấy danh sách tài khoản thành công", userService.search(q, role, status, page, size));
    }

    @GetMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> getById(@PathVariable Long id) {
        return ApiResponse.ok("Lấy thông tin tài khoản thành công", userService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.created("Tạo tài khoản thành công", userService.create(request));
    }

    @PutMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> update(@PathVariable Long id,
                                                            @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok("Cập nhật tài khoản thành công", userService.updateProfile(id, request));
    }

    @PutMapping("/{id:\\d+}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateRole(@PathVariable Long id,
                                                                @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.ok("Cập nhật role thành công",
                userService.updateRole(AuthenticatedUser.current().id(), id, request.getRole()));
    }

    @PutMapping("/{id:\\d+}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateStatus(@PathVariable Long id,
                                                                  @Valid @RequestBody UpdateStatusRequest request) {
        return ApiResponse.ok("Cập nhật trạng thái tài khoản thành công",
                userService.updateStatus(AuthenticatedUser.current().id(), id, request.getStatus()));
    }
}
