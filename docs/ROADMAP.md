# Lộ trình 18 giai đoạn

| # | Giai đoạn | Trạng thái |
|---|-----------|-----------|
| 0 | Project Foundation | Hoàn thành |
| 1 | Shared Foundation (common-web) | Hoàn thành, chưa build |
| 2 | Infrastructure (PostgreSQL, Redis, Kafka, Compose) | Hoàn thành, cấu hình đã kiểm tra, chưa chạy container |
| 3 | Config Server + Discovery Server | Code xong, chưa build |
| 4 | API Gateway | Code xong, chưa build |
| 5 | User Service + JWT | Code xong, chưa build |
| 6 | Course Service | Code xong, chưa build |
| 7 | Enrollment Service | Code xong, chưa build |
| 8 | Learning Progress Service | Code xong, chưa build |
| 9 | Assessment Service | Code xong, chưa build |
| 10 | Notification Service | Code xong, chưa build |
| 11 | Tích hợp microservices | Code xong; kiểm thử bằng `scripts/smoke-test.sh` (chưa chạy) |
| 12 | Testing toàn hệ thống | Có unit test + smoke e2e + k6; chưa chạy bằng Gradle |
| 13 | Security + Performance | Đã áp dụng (xem docs/guides/security.md); chưa đo tải thật |
| 14 | Docker hóa hoàn chỉnh | Dockerfile + compose đã viết, `compose config` hợp lệ, chưa build image |
| 15 | GitHub Actions + GHCR | Workflow đã viết, chưa chạy |
| 16 | VPS Deployment | Chỉ chuẩn bị file (deploy.sh, nginx, backup); KHÔNG đụng tới VPS |
| 17 | Prometheus, Grafana, EFK | Cấu hình đã viết, chưa chạy |
| 18 | Documentation, Backup, Rollback, Final Audit | Tài liệu + script xong; audit: xem docs/VERIFICATION.md |
