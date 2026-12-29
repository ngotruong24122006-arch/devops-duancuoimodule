package com.olp.userservice.controller;

import com.olp.userservice.dto.request.RefreshToken;
import com.olp.userservice.dto.request.RegisterRequest;
import com.olp.userservice.dto.request.UserLogin;
import com.olp.userservice.dto.response.ApiResponse;
import com.olp.userservice.dto.response.JWTResponse;
import com.olp.userservice.dto.response.UserResponse;
import com.olp.userservice.security.AuthenticatedUser;
import com.olp.userservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.created("Đăng ký thành công", authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<JWTResponse>> login(@Valid @RequestBody UserLogin request) {
        return ApiResponse.ok("Đăng nhập thành công", authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<JWTResponse>> refresh(@Valid @RequestBody RefreshToken request) {
        return ApiResponse.ok("Cấp lại token thành công", authService.refreshToken(request));
    }

    /** Thu hồi refresh token (đăng xuất). Cần access token hợp lệ. */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody RefreshToken request) {
        authService.revokeToken(AuthenticatedUser.current().id(), request);
        return ApiResponse.ok("Đã thu hồi refresh token", null);
    }
}
