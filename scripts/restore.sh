#!/usr/bin/env bash
# Khôi phục MỘT database từ file .dump. NGUY HIỂM: ghi đè dữ liệu hiện có của database đó.
#   ./scripts/restore.sh <tên_db> <file.dump>
# Nên dừng service sở hữu database trước (vd. docker compose stop user-service) và sao lưu lại trước khi khôi phục.
set -euo pipefail
cd "$(dirname "$0")/.."
DB="${1:-}"; FILE="${2:-}"
[ -n "$DB" ] && [ -f "$FILE" ] || { echo "Cách dùng: $0 <tên_db> <file.dump>" >&2; exit 2; }
case "$DB" in
    user_db|course_db|enrollment_db|progress_db|assessment_db|notification_db) ;;
    *) echo "Tên database không hợp lệ: $DB" >&2; exit 2;;
esac
ROLE="${DB%_db}_svc"
CONTAINER="${POSTGRES_CONTAINER:-olp-postgres}"

echo "CẢNH BÁO: sẽ GHI ĐÈ toàn bộ dữ liệu hiện có của database '$DB' bằng '$FILE'."
read -r -p "Gõ đúng tên database ($DB) để xác nhận: " answer
[ "$answer" = "$DB" ] || { echo "Đã hủy."; exit 1; }

docker exec -i "$CONTAINER" sh -c \
    "pg_restore -U \"\$POSTGRES_USER\" -d $DB --clean --if-exists --no-owner --role=$ROLE --exit-on-error" < "$FILE"
echo ">> Đã khôi phục $DB. Khởi động lại service tương ứng: docker compose start <service>"
