# common-web

Thư viện dùng chung **rất nhỏ** cho các service servlet (không dùng cho gateway WebFlux, config-server, discovery-server).

| Thành phần | Mục đích |
|---|---|
| `ApiResponse<T>`, `ErrorResponse`, `PageResponse<T>` | Khuôn response thống nhất |
| `GlobalExceptionHandler` | Chuẩn hóa lỗi 400/401/403/404/405/409/415/500, không lộ stack trace hay SQL |
| `AppException` (+ NotFound/Conflict/BadRequest/Forbidden/Unauthorized) | Lỗi nghiệp vụ có mã |
| `CorrelationIdFilter` | `X-Correlation-Id` xuyên suốt, đưa vào MDC |
| `GatewayHeaderAuthenticationFilter`, `AuthenticatedUser` | Tin header của gateway **chỉ khi** `X-Internal-Secret` đúng |
| `JsonAuthenticationEntryPoint`, `JsonAccessDeniedHandler` | 401/403 dạng JSON từ filter chain |
| `FeignHeaderPropagationInterceptor` | Truyền correlation id, secret nội bộ, danh tính khi gọi Feign |
| `logback-spring.xml` | Log JSON (profile `docker`/`prod`) có che password/token, log thường khi chạy local |
| `testFixtures` (`TestInfra`, `@IntegrationTest`) | Testcontainers PostgreSQL/Kafka/Redis dùng chung |

## Cách dùng trong service

```groovy
dependencies {
    implementation project(':common-web')
    testImplementation testFixtures(project(':common-web'))
}
```

Bắt buộc cấu hình `olp.security.internal-secret` (không có giá trị mặc định, thiếu thì service không khởi động).

`GatewayHeaderAuthenticationFilter` **không** được khai báo thành bean (Spring Boot sẽ tự đăng ký thêm vào servlet chain). Tạo bằng `new` trong `SecurityConfig` của từng service:

```java
http.addFilterBefore(new GatewayHeaderAuthenticationFilter(props.getInternalSecret()),
        UsernamePasswordAuthenticationFilter.class);
```
