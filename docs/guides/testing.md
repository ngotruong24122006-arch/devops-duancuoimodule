# Kiểm thử

| Lớp | Cách chạy | Nội dung |
|---|---|---|
| Unit | `./gradlew test` | Grader (chấm điểm), ProgressCalculator, EmailRetryPolicy, AuthService (khóa tài khoản, xoay vòng refresh token), RouteValidator, JwtUtils, GlobalExceptionHandler, bộ lọc header gateway |
| Tích hợp | `common-web` cung cấp `TestInfra` (Testcontainers Postgres/Kafka/Redis) và `@IntegrationTest` | Dùng để viết test tích hợp theo từng service; cần Docker |
| End-to-end | `./scripts/smoke-test.sh` | 57 kiểm tra qua gateway: đăng ký/đăng nhập, phân quyền, chống giả mạo header, khóa học, ghi danh, tiến độ, bài kiểm tra, thông báo Kafka |
| Tải | `k6 run tests/k6/smoke.js`, `tests/k6/load.js` | Ngưỡng p95 và tỉ lệ lỗi |
| Bảo mật | Trivy trong CI | Mã nguồn, dependency, cấu hình, image |

Báo cáo coverage: `build/reports/jacoco/test/html/index.html` của từng module.
Lưu ý trung thực: xem [docs/VERIFICATION.md](../VERIFICATION.md) để biết phần nào đã chạy thật, phần nào chưa.
