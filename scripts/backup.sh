#!/usr/bin/env bash
# Sao lưu 6 database bằng pg_dump (định dạng custom, nén) vào ./backups/<thời-gian>/.
#   ./scripts/backup.sh            Giữ bản sao lưu BACKUP_RETENTION_DAYS ngày (mặc định 14)
# Chỉ xóa các thư mục sao lưu CŨ trong ./backups do chính script này tạo; không đụng tới dữ liệu đang chạy.
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
CONTAINER="${POSTGRES_CONTAINER:-olp-postgres}"
BACKUP_ROOT="${BACKUP_DIR:-./backups}"
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-14}"
DATABASES=(user_db course_db enrollment_db progress_db assessment_db notification_db)
STAMP="$(date +%Y%m%d-%H%M%S)"
TARGET="$BACKUP_ROOT/$STAMP"
mkdir -p "$TARGET"

docker inspect -f '{{.State.Running}}' "$CONTAINER" 2>/dev/null | grep -q true \
    || { echo "Container $CONTAINER không chạy" >&2; exit 1; }

for db in "${DATABASES[@]}"; do
    out="$TARGET/$db.dump"
    echo ">> pg_dump $db"
    docker exec "$CONTAINER" sh -c "pg_dump -U \"\$POSTGRES_USER\" -Fc --no-owner $db" > "$out"
    # Kiểm tra bản dump đọc được; hỏng thì dừng ngay, không báo thành công giả
    docker exec -i "$CONTAINER" pg_restore --list < "$out" > /dev/null \
        || { echo "Bản sao lưu $db bị hỏng" >&2; exit 1; }
done

( cd "$TARGET" && sha256sum ./*.dump > SHA256SUMS )
echo ">> Hoàn tất: $TARGET"

if [ "$RETENTION_DAYS" -gt 0 ] 2>/dev/null; then
    find "$BACKUP_ROOT" -mindepth 1 -maxdepth 1 -type d -name '20??????-??????' -mtime "+$RETENTION_DAYS" \
        -exec echo ">> Xóa bản sao lưu cũ:" {} \; -exec rm -rf {} +
fi
