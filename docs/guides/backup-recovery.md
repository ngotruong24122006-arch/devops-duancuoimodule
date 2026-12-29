# Sao lưu và khôi phục

- Sao lưu: `./scripts/backup.sh` ghi `backups/<thời-gian>/<db>.dump` (pg_dump định dạng custom), kiểm tra từng file đọc được, tạo `SHA256SUMS`, và xóa các thư mục sao lưu cũ hơn `BACKUP_RETENTION_DAYS` (mặc định 14, đặt 0 để tắt).
- Khôi phục một database: dừng service sở hữu nó, `./scripts/restore.sh <db> <file.dump>`; script ghi đè dữ liệu nên yêu cầu bạn gõ lại tên database để xác nhận. Sau đó `docker compose start <service>`.
- Redis chỉ chứa cache nên không cần sao lưu. Kafka giữ sự kiện 7 ngày; bảng outbox đảm bảo sự kiện chưa gửi không mất.
- Diễn tập khôi phục định kỳ trên máy khác trước khi cần dùng thật.
