# api-gateway

Điểm vào duy nhất, cấu trúc theo dự án mẫu (`com.olp.apigateway`):

| Thành phần | Vai trò |
|---|---|
| `config/GatewayRoutesConfig` | Route `/{service-id}/**` -> `lb://{service-id}`, cắt tiền tố bằng rewritePath |
| `config/SecurityConfig` | WebFlux security cho phép tất cả (xác thực làm ở GlobalFilter) |
| `config/RouteRule`, `config/RouteValidator` | Bảng phân quyền (method + path + role), deny by default; danh sách endpoint công khai |
| `utils/JwtUtils` | Kiểm tra JWT HS256 (`jwt.secret`), đọc claim `userId`, `roles` |
| `filter/JwtAuthenticationFilter` | Xóa header giả, kiểm tra JWT + quyền, gắn `X-Auth-*` và `X-Internal-Secret` |
| `filter/CorrelationIdGlobalFilter` | Gắn/chuyển `X-Correlation-Id` |

- Cổng: **8080**. URL ví dụ: `POST /user-service/api/auth/login`, `GET /course-service/api/courses`.
- Cấu hình bí mật qua biến môi trường: `JWT_SECRET`, `INTERNAL_SECRET`.
- Không có rate limit ở gateway (Nginx đảm nhiệm).
