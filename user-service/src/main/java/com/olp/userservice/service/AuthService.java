package com.olp.userservice.service;

import com.olp.userservice.constant.Role;
import com.olp.userservice.dto.request.RefreshToken;
import com.olp.userservice.dto.request.RegisterRequest;
import com.olp.userservice.dto.request.UserLogin;
import com.olp.userservice.dto.response.JWTResponse;
import com.olp.userservice.dto.response.UserResponse;
import com.olp.userservice.entity.User;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    /** Dùng chung cho đăng ký và admin tạo tài khoản. */
    User createUser(String username, String email, String rawPassword, String fullName, String phone, Role role);

    JWTResponse login(UserLogin request);

    JWTResponse refreshToken(RefreshToken request);

    /** Thu hồi một refresh token của chính người dùng (đăng xuất). */
    void revokeToken(Long userId, RefreshToken request);

    /** Thu hồi mọi phiên (đổi mật khẩu, đổi role, khóa tài khoản). */
    void revokeAllSessions(Long userId);
}
