# Hạ tầng local (Stage 2)

Gồm PostgreSQL 16, Redis 7, Kafka 3.9 (KRaft, một broker). Tất cả nằm trong network `olp-net`, dữ liệu lưu ở volume có tên (`olp-postgres-data`, `olp-redis-data`, `olp-kafka-data`).

## Khởi động

```bash
cp .env.example .env        # đổi mọi giá trị CHANGE_ME
docker compose config -q     # kiểm tra cấu hình
docker compose up -d
docker compose ps            # chờ postgres, redis, kafka ở trạng thái healthy; kafka-init thoát với code 0
./scripts/infra-check.sh     # kiểm tra kết nối
```

Windows: chạy `infra-check.sh` trong Git Bash hoặc WSL.

## Thiết kế bảo mật
- Cổng chỉ mở trên `127.0.0.1`, không lộ ra mạng ngoài.
- Mỗi service một database và một role riêng (`user_svc`, `course_svc`, ...). Role chỉ vào được database của mình (PUBLIC bị thu hồi CONNECT). `infra-check.sh` kiểm tra điều này.
- Redis bắt buộc mật khẩu. Kafka tắt tự tạo topic; topic tạo bởi `infra/kafka/topics.txt`.
- `no-new-privileges`, giới hạn bộ nhớ từng container, không dùng `privileged`.
- Secret chỉ nằm trong `.env` (đã nằm trong `.gitignore`).

## Kết nối từ ứng dụng chạy trên máy host
| Dịch vụ | Địa chỉ |
|---|---|
| PostgreSQL | `localhost:5432` (user theo từng service) |
| Redis | `localhost:6379` (mật khẩu `REDIS_PASSWORD`) |
| Kafka | `localhost:29092` |

Trong Docker network (từ Stage 14) dùng `postgres:5432`, `redis:6379`, `kafka:9092`.

## Lưu ý
- Script init Postgres chỉ chạy **lần đầu** khi volume rỗng. Đổi mật khẩu role về sau phải dùng `ALTER ROLE`. Không xóa volume để "reset" nếu chưa chắc: sẽ mất dữ liệu.
- Thêm topic: sửa `infra/kafka/topics.txt` rồi `docker compose up kafka-init`.
- Công cụ xem Kafka: `docker compose --profile tools up -d` rồi mở http://localhost:8090.
