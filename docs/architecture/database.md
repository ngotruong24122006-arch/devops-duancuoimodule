# Kiến trúc cơ sở dữ liệu

Mỗi service có database và role PostgreSQL riêng (`infra/postgres/init/01-init-databases.sh`), không service nào đọc database của service khác. Schema do Flyway quản lý (`src/main/resources/db/migration`), Hibernate chỉ `validate`.

```mermaid
erDiagram
  users ||--o{ refresh_tokens : has
  categories ||--o{ courses : groups
  courses ||--o{ sections : has
  sections ||--o{ lessons : has
  lessons ||--o{ materials : has
  assessments ||--o{ questions : has
  questions ||--o{ question_options : has
  assessments ||--o{ attempts : has
  attempts ||--o{ attempt_answers : has
```

| Database | Bảng chính |
|---|---|
| user_db | users, refresh_tokens |
| course_db | categories, courses, sections, lessons, materials, outbox_events |
| enrollment_db | enrollments (UNIQUE student_id+course_id), processed_events, outbox_events |
| progress_db | lesson_progress, course_progress, learning_history, processed_events, outbox_events |
| assessment_db | assessments, questions, question_options, attempts, attempt_answers, outbox_events |
| notification_db | notifications (UNIQUE event_id+user_id) |

Tham chiếu giữa service (vd. `course_id` trong enrollments) là số nguyên thường, không có khóa ngoại liên database; tính nhất quán đạt được qua Feign (kiểm tra lúc ghi) và sự kiện Kafka. Ràng buộc đáng chú ý: một lượt làm bài đang mở duy nhất cho mỗi (bài kiểm tra, học viên) nhờ unique index một phần `uk_attempts_one_open`.
