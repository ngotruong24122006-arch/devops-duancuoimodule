# Sự kiện Kafka

Phong bì chung: `{eventId, eventType, occurredAt, correlationId, data}` (chuỗi JSON). Topic tạo bởi `infra/kafka/topics.txt` (auto-create tắt).

| Topic | Producer | Consumer | `data` |
|---|---|---|---|
| enrollment.created | enrollment | progress, notification | enrollmentId, studentId, courseId, courseTitle, instructorId |
| enrollment.cancelled | enrollment | notification | như trên |
| course.published | course | notification | courseId, title, instructorId |
| progress.lesson-completed | progress | (dành cho mở rộng) | studentId, courseId, lessonId, percentComplete |
| progress.course-completed | progress | enrollment, notification | studentId, courseId, courseTitle |
| assessment.graded | assessment | notification | attemptId, assessmentId, assessmentTitle, courseId, studentId, score, maxScore, percent, passed |
| notification.dlq | notification | (điều tra thủ công) | bản ghi lỗi nguyên bản |

Độ tin cậy:
- **Transactional outbox** ở course, enrollment, progress, assessment: sự kiện ghi cùng transaction với dữ liệu, `OutboxPublisher` gửi lên Kafka theo thứ tự (`FOR UPDATE SKIP LOCKED`, nhiều instance an toàn). Giao ít nhất một lần.
- **Consumer idempotent**: enrollment và progress ghi `processed_events`; notification dùng UNIQUE (event_id, user_id).
- **Lỗi**: thử lại 3 lần (1 giây); payload hỏng không thử lại; notification chuyển sang `notification.dlq`, enrollment/progress ghi log rồi bỏ qua bản ghi.
