# ADR-001: Phiên bản công nghệ và cấu trúc dự án

**Trạng thái:** Chấp nhận (Stage 0)

## Quyết định
- **Java 21**, **Spring Boot 3.5.6**, **Spring Cloud 2025.0.0** (release train "Northfields", tương thích Boot 3.5.x), Gradle 8.14.3 (Groovy DSL).
- Phiên bản quản lý tập trung bằng `gradle/libs.versions.toml` và BOM của Spring Boot / Spring Cloud. Module không tự khai báo phiên bản rời rạc (trừ thư viện đã đặt trong catalog).
- **Gradle multi-project một repo** (monorepo): dễ build, test, CI theo từng service (`./gradlew :user-service:test`).
- Gateway dùng `spring-cloud-starter-gateway-server-webflux` (tên artifact mới của Spring Cloud 2025.0).
- Mỗi service servlet dùng Flyway + PostgreSQL, Actuator + Prometheus, log JSON bằng logstash-logback-encoder.

## Hệ quả
- Một module nhỏ `common-web` chỉ chứa phần cross-cutting (ApiResponse, ErrorResponse, GlobalExceptionHandler, CorrelationIdFilter). Không chia sẻ entity, không chia sẻ DTO nghiệp vụ.
- Mỗi service đóng gói thành `app.jar` bằng `bootJar`, Dockerfile multi-stage ở Stage 14.

## Cần kiểm chứng khi build thật
Tên artifact và phiên bản (Spring Cloud 2025.0.0, springdoc 2.8.x, logstash-encoder 8.x) chưa được biên dịch trong môi trường tạo mã này vì không truy cập được Maven Central. Chạy `./gradlew build` trên máy có mạng và báo lỗi nếu có.
