# ADR-003: Sự kiện Kafka, outbox và idempotency

**Trạng thái:** Chấp nhận

- Sự kiện phát qua **transactional outbox**: ghi bảng `outbox_event` cùng transaction với dữ liệu nghiệp vụ, một scheduler đẩy sang Kafka. Tránh trường hợp ghi DB thành công nhưng mất sự kiện.
- Mỗi sự kiện có `eventId` (UUID), `eventType`, `occurredAt`, `correlationId`.
- Consumer idempotent: bảng `processed_event(event_id unique)` hoặc ràng buộc duy nhất ở bảng đích, nên xử lý lại không tạo bản ghi trùng.
- Notification retry có giới hạn, quá số lần thì chuyển sang dead-letter topic.
