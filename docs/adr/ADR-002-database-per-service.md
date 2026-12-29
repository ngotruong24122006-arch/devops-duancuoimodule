# ADR-002: Database riêng cho từng service

**Trạng thái:** Chấp nhận

Một PostgreSQL instance, nhiều database (`user_db`, `course_db`, `enrollment_db`, `progress_db`, `assessment_db`, `notification_db`), mỗi database có user riêng với quyền tối thiểu (Stage 2). Schema chỉ thay đổi qua Flyway; `spring.jpa.hibernate.ddl-auto=validate`.
