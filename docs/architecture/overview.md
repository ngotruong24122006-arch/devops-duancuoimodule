# Kiến trúc tổng quan

## Sơ đồ

```mermaid
flowchart LR
    Client([Client / Web / App]) --> Nginx[Nginx + HTTPS]
    Nginx --> GW[api-gateway :8080]
    GW -->|JWT + RBAC| USER[user-service :8081]
    GW --> COURSE[course-service :8082]
    GW --> ENROLL[enrollment-service :8083]
    GW --> PROGRESS[learning-progress-service :8084]
    GW --> ASSESS[assessment-service :8085]
    GW --> NOTIF[notification-service :8086]

    CFG[config-server :8888] -. cấu hình .-> GW & USER & COURSE & ENROLL & PROGRESS & ASSESS & NOTIF
    EUR[discovery-server :8761] -. đăng ký / khám phá .- GW & USER & COURSE & ENROLL & PROGRESS & ASSESS & NOTIF

    ENROLL -- Feign --> COURSE
    PROGRESS -- Feign --> ENROLL
    PROGRESS -- Feign --> COURSE
    ASSESS -- Feign --> ENROLL

    ENROLL == enrollment.* ==> K[(Kafka)]
    ASSESS == assessment.* ==> K
    PROGRESS == progress.* ==> K
    COURSE == course.* ==> K
    K ==> NOTIF
    K ==> PROGRESS

    USER --- PG1[(user_db)]
    COURSE --- PG2[(course_db)]
    ENROLL --- PG3[(enrollment_db)]
    PROGRESS --- PG4[(progress_db)]
    ASSESS --- PG5[(assessment_db)]
    NOTIF --- PG6[(notification_db)]
    COURSE --- R[(Redis)]
    GW --- R
```

## Service và dữ liệu

| Service | Cổng | Database | Kafka | Redis |
|---|---|---|---|---|
| config-server | 8888 | (Git/native) | - | - |
| discovery-server | 8761 | - | - | - |
| api-gateway | 8080 | - | - | - |
| user-service | 8081 | user_db | - | - |
| course-service | 8082 | course_db | phát `course.published` | cache catalog |
| enrollment-service | 8083 | enrollment_db | phát `enrollment.created/cancelled` | - |
| learning-progress-service | 8084 | progress_db | nghe `enrollment.*`, phát `progress.course-completed` | - |
| assessment-service | 8085 | assessment_db | phát `assessment.graded` | - |
| notification-service | 8086 | notification_db | nghe mọi topic | - |

Mỗi service có schema riêng, quản lý bằng Flyway. Không service nào đọc DB của service khác.

## Giao tiếp
- **Đồng bộ (OpenFeign + Resilience4j timeout/retry/circuit breaker):** kiểm tra quyền truy cập khóa học, lấy thông tin khóa học.
- **Bất đồng bộ (Kafka):** sự kiện nghiệp vụ. Consumer idempotent (bảng `processed_event` hoặc khóa duy nhất theo `eventId`).
- **Eventual consistency:** enrollment lưu DB rồi phát sự kiện bằng transactional outbox (quyết định ở ADR-003).

## Bảo mật
Gateway xác thực JWT, kiểm tra vai trò và gắn header nội bộ đã ký bằng secret. Service con chỉ tin header khi có `X-Internal-Secret` đúng (cùng cơ chế đã dùng ở dự án Telehealth). Secret lấy từ biến môi trường, không lưu trong Git.

## Correlation ID
Gateway sinh `X-Correlation-Id` nếu client chưa gửi; mọi service đưa vào MDC và log JSON, Feign và Kafka header truyền tiếp.
