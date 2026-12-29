# Online Learning Platform (OLP)

Hệ thống học trực tuyến theo kiến trúc microservices: 9 service Spring Boot 3.5 / Java 21, PostgreSQL (database riêng cho từng service), Redis, Kafka, Docker Compose, CI/CD GitHub Actions, giám sát Prometheus + Grafana, log tập trung Fluent Bit + Elasticsearch + Kibana.

| Service | Cổng | Vai trò |
|---|---|---|
| config-server | 8888 | Cấu hình tập trung (thư mục `config-repo/`), có basic auth |
| discovery-server | 8761 | Eureka, có basic auth |
| api-gateway | 8080 | Cổng duy nhất: route `/{service}/**`, JWT, phân quyền, CORS, correlation id |
| user-service | 8081 | Đăng ký/đăng nhập/refresh/logout, hồ sơ, vai trò, trạng thái |
| course-service | 8082 | Danh mục, khóa học, chương, bài học, tài liệu, xuất bản |
| enrollment-service | 8083 | Ghi danh/hủy, kiểm tra quyền truy cập khóa học |
| learning-progress-service | 8084 | Tiến độ, hoàn thành bài học, % hoàn thành, lịch sử |
| assessment-service | 8085 | Bài kiểm tra, câu hỏi, làm bài, chấm điểm |
| notification-service | 8086 | Thông báo trong hệ thống + email, retry, chống trùng |

## Chạy nhanh trên máy

```bash
cp .env.example .env            # đổi mọi giá trị CHANGE_ME (xem docs/guides/security.md để sinh secret)
docker compose up -d --build    # lần đầu mất vài phút để build
./scripts/smoke-test.sh         # kiểm thử luồng nghiệp vụ end-to-end qua gateway
```

Gateway: `http://127.0.0.1:8080`. Hướng dẫn đầy đủ: [docs/guides/local-development.md](docs/guides/local-development.md).

## Tài liệu

- Kiến trúc: [docs/architecture/overview.md](docs/architecture/overview.md), [CSDL](docs/architecture/database.md), [luồng xác thực](docs/architecture/auth-flow.md), [sự kiện Kafka](docs/architecture/kafka-events.md)
- API: [docs/api/api-list.md](docs/api/api-list.md)
- Hướng dẫn: [local](docs/guides/local-development.md) · [Docker](docs/guides/docker.md) · [kiểm thử](docs/guides/testing.md) · [CI/CD](docs/guides/ci-cd.md) · [triển khai VPS](docs/guides/vps-deployment.md) · [giám sát và log](docs/guides/monitoring-logging.md) · [sao lưu/khôi phục](docs/guides/backup-recovery.md) · [bảo mật](docs/guides/security.md) · [xử lý sự cố](docs/guides/troubleshooting.md)
- Quyết định kiến trúc: [docs/adr](docs/adr) · Trạng thái kiểm chứng: [docs/VERIFICATION.md](docs/VERIFICATION.md)
