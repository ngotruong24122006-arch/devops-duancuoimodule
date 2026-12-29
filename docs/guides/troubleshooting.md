# Xử lý sự cố

| Triệu chứng | Nguyên nhân thường gặp / cách xử lý |
|---|---|
| Service khởi động lại liên tục | `docker compose logs <service>`; thường thiếu biến `.env`, sai mật khẩu DB (volume Postgres đã tạo trước đó với mật khẩu cũ: đổi mật khẩu role bằng `ALTER ROLE`, KHÔNG xóa volume) |
| `401` khi service gọi service | `INTERNAL_SECRET` khác nhau giữa các service |
| `503 SERVICE_UNAVAILABLE` | Service đích chưa đăng ký Eureka, hoặc circuit breaker đang mở; xem `docker compose ps`, Eureka `127.0.0.1:8761` (cần SSH tunnel) |
| Không nhận thông báo | Kafka/consumer chậm; xem `docker compose logs notification-service`, topic `notification.dlq`; email cần `MAIL_ENABLED=true` + SMTP |
| Tiến độ 404 ngay sau ghi danh | Consumer tạo tiến độ chưa kịp; gọi complete lesson cũng tự tạo |
| `429` | Nginx `limit_req` (30 req/s mỗi IP) hoặc tài khoản bị khóa tạm 15 phút do đăng nhập sai 5 lần |
| `403` khi xem bài học | Chưa ghi danh hoặc khóa học DRAFT |
| Flyway báo checksum sai | Không sửa migration đã chạy; thêm file `V2__...` mới |
| Hết RAM | Tắt monitoring hoặc tăng RAM; xem giới hạn trong compose |
