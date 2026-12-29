# Bảo mật

Sinh secret: `openssl rand -base64 48` (JWT_SECRET, tối thiểu 32 byte), `openssl rand -hex 32` (INTERNAL_SECRET), mật khẩu mạnh cho phần còn lại. Không commit `.env`.

- Một cổng vào (gateway), mọi thứ khác không công khai. Gateway xóa `X-Auth-*`/`X-Internal-Secret` do client gửi rồi tự gắn lại; service chỉ tin header khi secret nội bộ khớp (so sánh hằng thời gian).
- Config Server và Eureka có basic auth. Config Server chỉ nhận cấu hình không bí mật; bí mật đi qua biến môi trường.
- Mật khẩu BCrypt; refresh token băm SHA-256, xoay vòng và phát hiện dùng lại; khóa tạm khi đăng nhập sai nhiều lần; thông báo đăng nhập sai không lộ tài khoản có tồn tại hay không.
- Mỗi service có role DB riêng (least privilege). Container chạy user không phải root, `no-new-privileges`, giới hạn bộ nhớ.
- Log không chứa mật khẩu/JWT (bộ che trong logback); lỗi 500 không lộ chi tiết nội bộ.
- Rate limit ở Nginx (`limit_req`, 30 req/s mỗi IP) vì gateway theo mẫu không dùng Redis rate limiter; khóa tạm tài khoản sau 5 lần đăng nhập sai ở user-service; CORS giới hạn theo `CORS_ALLOWED_ORIGINS`.
- Trivy trong CI; cập nhật dependency định kỳ.
- Hạn chế đã biết: access token chưa bị thu hồi ngay khi khóa tài khoản (hết hạn sau tối đa 15 phút); Elasticsearch không bật xpack security (chỉ localhost).
