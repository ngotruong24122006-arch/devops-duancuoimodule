#!/usr/bin/env bash
# Quay về phiên bản triển khai trước đó (đọc từ .deploy/previous_tag). Chạy trên máy đích.
#   ./scripts/rollback.sh        (hỏi xác nhận)      ./scripts/rollback.sh --yes
set -euo pipefail
cd "$(dirname "$0")/.."
PREVIOUS="$(cat .deploy/previous_tag 2>/dev/null || true)"
CURRENT="$(cat .deploy/current_tag 2>/dev/null || true)"
[ -n "$PREVIOUS" ] || { echo "Không có phiên bản trước đó để quay về." >&2; exit 1; }
echo "Hiện tại: ${CURRENT:-?}  ->  quay về: $PREVIOUS"
if [ "${1:-}" != "--yes" ]; then
    read -r -p "Gõ 'yes' để xác nhận rollback: " answer
    [ "$answer" = "yes" ] || { echo "Đã hủy."; exit 1; }
fi
exec ./scripts/deploy.sh "$PREVIOUS"
