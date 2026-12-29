# Luồng xác thực và phân quyền

```mermaid
sequenceDiagram
  participant C as Client
  participant G as API Gateway
  participant U as user-service
  participant S as Service nghiệp vụ
  C->>G: POST /user-service/api/auth/login
  G->>U: rewritePath /user-service/** -> /**
  U-->>C: accessToken (15 phút) + refreshToken (7 ngày)
  C->>G: GET /{service}/api/... + Bearer accessToken
  G->>G: xóa X-Auth-* do client gửi, xác minh JWT, kiểm tra RouteValidator
  G->>S: thêm X-Auth-User-Id/Username/Roles + X-Internal-Secret
  S->>S: chỉ tin header khi X-Internal-Secret khớp
```

- Access token: JWT HS256, claim `sub` và `username`, `userId`, `roles` (dạng `ROLE_ADMIN`...), như dự án mẫu. Chỉ gateway cần xác minh; secret chung `jwt.secret`.
- Refresh token: chuỗi ngẫu nhiên, DB chỉ lưu SHA-256. Mỗi lần refresh sẽ xoay vòng token; dùng lại token đã thu hồi bị coi là bị đánh cắp và thu hồi toàn bộ phiên của người dùng.
- Khóa tạm 15 phút sau 5 lần đăng nhập sai. Đổi mật khẩu, đổi vai trò hay khóa tài khoản đều thu hồi mọi refresh token (access token còn sống tối đa 15 phút).
- Bảng quy tắc phân quyền nằm ở `RouteValidator` + `RouteRule` (api-gateway); đường dẫn không có quy tắc bị từ chối (deny by default). Tiền tố `/{service-id}` được cắt bởi `GatewayRoutesConfig` (rewritePath) trước khi chuyển tiếp. Mỗi service kiểm tra lại bằng `@PreAuthorize` và kiểm tra quyền sở hữu tài nguyên (giảng viên chỉ sửa khóa học của mình, học viên chỉ xem bài làm của mình).
- `/internal/**` chỉ nhận role `SERVICE` (service gọi service bằng Feign mang secret nội bộ) và gateway không route các đường dẫn này.
