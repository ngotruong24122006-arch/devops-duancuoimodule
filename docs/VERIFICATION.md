# Trạng thái kiểm chứng (trung thực)

Môi trường soạn mã không truy cập được Maven Central / Gradle Plugin Portal (HTTP 403) và không có Docker daemon, nên **chưa biên dịch và chưa chạy cả hệ thống**. Cần chạy trên máy của bạn: `./gradlew build` rồi `docker compose up -d --build` và `./scripts/smoke-test.sh`.

## Đã kiểm tra thật
| Kiểm tra | Kết quả |
|---|---|
| Phân tích cú pháp 233 file Java (javac parser) | 0 lỗi cú pháp |
| Mọi `import com.olp.*` trỏ tới lớp tồn tại | Đạt (ngoại trừ lớp lồng nhau mà công cụ không nhận diện, đã kiểm tay) |
| 6 file migration Flyway chạy trên PostgreSQL 17 thật | Đạt |
| Đối chiếu 17 entity / 139 trường với schema DB thật (tên cột, kiểu, nullable) và tên thuộc tính trong truy vấn Spring Data | Không lệch |
| SQL `INSERT ... ON CONFLICT DO NOTHING` của tiến độ | Chạy đúng trên PostgreSQL thật |
| 10 test logic thuần (Grader, ProgressCalculator, EmailRetryPolicy) chạy bằng javac + bộ assert tối giản | 10/10 đạt |
| YAML (kể cả kiểm tra khóa trùng), TOML, JSON dashboard | Hợp lệ |
| `docker compose config` cho compose chính và compose + monitoring | Hợp lệ |
| `bash -n` cho mọi script | Hợp lệ |

## CHƯA kiểm tra (rủi ro còn lại)
- Biên dịch Java với Spring/Lombok/jjwt (có thể còn lỗi kiểu, import thư viện, chữ ký phương thức).
- Chạy test JUnit/Mockito/Testcontainers (đã viết AuthServiceImplTest, RouteValidatorTest, JwtUtilsTest, GlobalExceptionHandlerTest... nhưng chưa chạy bằng Gradle).
- Khởi động Spring thật: cấu hình Config Server/Eureka/Gateway (tên thuộc tính gateway `spring.cloud.gateway.server.webflux.*` theo Spring Cloud 2025.0), Hibernate `validate`, Kafka listener, Feign + circuit breaker.
- Build image Docker, healthcheck, thứ tự khởi động; script `01-init-databases.sh` trên Postgres container thật.
- Toàn bộ `scripts/smoke-test.sh`, deploy/backup/restore, Fluent Bit → Elasticsearch, Prometheus rules (chưa qua `promtool`), GitHub Actions.
- Hiệu năng/tải (k6) và quét Trivy.

Khi có lỗi build, gửi log `./gradlew build` để sửa tiếp.

## Cập nhật: api-gateway và user-service theo dự án mẫu

- Đường dẫn client đổi thành `/{service-id}/api/...` (ví dụ `/user-service/api/auth/login`); smoke-test, k6, nginx, docs đã đồng bộ.
- JWT: claim `userId`, `username`, `roles` (`ROLE_X`); đăng nhập gửi `{username, password}` (username hoặc email).
- Gateway không còn rate limiter Redis (theo mẫu); giới hạn tốc độ do Nginx `limit_req`.
- Đã chạy lại: ParseCheck 242 file 0 lỗi cú pháp, impcheck (2 false positive lớp lồng), YAML, `docker compose config`, schemacheck 17 entity / 139 field 0 lỗi.
- Chưa biên dịch (Gradle/Maven bị chặn) nên Lombok, Spring Security, Spring Cloud Gateway và các test mới (`AuthServiceImplTest`, `RouteValidatorTest`, `JwtUtilsTest`) chưa được chạy.
