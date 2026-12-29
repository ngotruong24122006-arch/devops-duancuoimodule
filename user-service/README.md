# user-service

Tài khoản, đăng nhập, JWT, refresh token, hồ sơ, vai trò STUDENT/INSTRUCTOR/ADMIN. Cấu trúc theo `identity-service` của dự án mẫu (`com.olp.userservice`):

`constant/` (Role, UserStatus) · `entity/` · `repository/` · `dto/request`, `dto/response` · `exception/` · `security/` (AuthenticatedUser, GatewayAuthenticationFilter, `jwt/JwtProvider`, `principal/CustomUserDetail*`) · `service/` + `service/impl/` · `controller/` · `config/` (SecurityConfig, DataInitializer).

- Cổng: **8081**. Endpoint `/api/auth/{register,login,refresh,logout}`, `/api/users/**`, nội bộ `/internal/users/{id}/contact`.
- JWT tạo ở `security/jwt/JwtProvider` (claim `userId`, `username`, `roles` dạng `ROLE_X`); cấu hình `jwt.secret`, `jwt.expiration`, `jwt.refresh-expiration` (ms).
- Giữ thêm so với mẫu: refresh token băm SHA-256 + xoay vòng, khóa tạm 15 phút sau 5 lần sai, đăng nhập bằng username hoặc email, ADMIN không tự đăng ký.
