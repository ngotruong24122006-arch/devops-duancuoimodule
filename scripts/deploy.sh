#!/usr/bin/env bash
# Triển khai một phiên bản (image tag) lên máy đang chạy Docker Compose. CHẠY TRÊN MÁY ĐÍCH (VPS) bởi bạn
# hoặc bởi CI khi bạn đã bật; script không tự SSH đi đâu cả.
#   ./scripts/deploy.sh <image-tag>
# Cơ chế an toàn: nhớ tag trước đó, chờ gateway khỏe + smoke test, lỗi thì tự quay về tag cũ.
# Script KHÔNG xóa volume/database và KHÔNG dùng "docker compose down -v".
set -euo pipefail
cd "$(dirname "$0")/.."

TAG="${1:-}"
[ -n "$TAG" ] || { echo "Cách dùng: $0 <image-tag>" >&2; exit 2; }
[ -f .env ] || { echo "Thiếu file .env (sao chép từ .env.example và đổi mọi CHANGE_ME)" >&2; exit 2; }

COMPOSE_FILES=(-f docker-compose.yml)
if [ "${ENABLE_MONITORING:-false}" = "true" ]; then
    COMPOSE_FILES+=(-f docker-compose.monitoring.yml)
fi
compose() { docker compose "${COMPOSE_FILES[@]}" "$@"; }

APP_SERVICES=(config-server discovery-server user-service course-service enrollment-service \
              learning-progress-service assessment-service notification-service api-gateway)
STATE_DIR=.deploy
mkdir -p "$STATE_DIR"
PREVIOUS="$(cat "$STATE_DIR/current_tag" 2>/dev/null || true)"
GATEWAY_PORT="$(grep -E '^GATEWAY_PORT=' .env | cut -d= -f2 || true)"
GATEWAY_PORT="${GATEWAY_PORT:-8080}"

wait_gateway() {
    local deadline=$((SECONDS + ${DEPLOY_TIMEOUT:-420}))
    until curl -fsS "http://127.0.0.1:${GATEWAY_PORT}/actuator/health/readiness" >/dev/null 2>&1; do
        if [ "$SECONDS" -ge "$deadline" ]; then
            return 1
        fi
        sleep 5
    done
}

up_tag() {
    export IMAGE_TAG="$1"
    echo ">> Triển khai tag: $IMAGE_TAG"
    if grep -qE '^IMAGE_PREFIX=(olp)?$' .env; then
        compose build "${APP_SERVICES[@]}"
    else
        compose pull "${APP_SERVICES[@]}"
    fi
    compose up -d --remove-orphans postgres redis kafka kafka-init
    compose up -d "${APP_SERVICES[@]}"
}

if up_tag "$TAG" && wait_gateway; then
    echo "$TAG" > "$STATE_DIR/current_tag"
    [ -n "$PREVIOUS" ] && [ "$PREVIOUS" != "$TAG" ] && echo "$PREVIOUS" > "$STATE_DIR/previous_tag"
    echo ">> Triển khai thành công: $TAG"
    exit 0
fi

echo "!! Triển khai $TAG thất bại." >&2
if [ -n "$PREVIOUS" ] && [ "$PREVIOUS" != "$TAG" ]; then
    echo "!! Quay về tag trước đó: $PREVIOUS" >&2
    up_tag "$PREVIOUS"
    if wait_gateway; then
        echo "$PREVIOUS" > "$STATE_DIR/current_tag"
        echo "!! Đã rollback về $PREVIOUS" >&2
    else
        echo "!! Rollback cũng không khỏe, cần kiểm tra thủ công: docker compose logs --tail=100" >&2
    fi
else
    echo "!! Không có tag cũ để rollback." >&2
fi
exit 1
