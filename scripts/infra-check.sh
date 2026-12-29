#!/bin/bash
# Kiểm tra hạ tầng: PostgreSQL (từng role chỉ vào được DB của mình), Redis, Kafka (topic).
# Chạy từ thư mục gốc dự án sau khi `docker compose up -d`.
set -uo pipefail
cd "$(dirname "$0")/.."

if [ ! -f .env ]; then echo "Chưa có file .env (cp .env.example .env)"; exit 1; fi
set -a; . ./.env; set +a

fail=0
ok()   { echo "  [OK]   $*"; }
bad()  { echo "  [FAIL] $*"; fail=1; }

echo "== PostgreSQL =="
docker compose exec -T postgres pg_isready -U "$POSTGRES_USER" -d postgres >/dev/null 2>&1 && ok "pg_isready" || bad "pg_isready"

check_db() {   # db role password
    if docker compose exec -T -e PGPASSWORD="$3" postgres psql -h localhost -U "$2" -d "$1" -tAc "SELECT 1" 2>/dev/null | grep -q 1; then
        ok "$2 vào được $1"
    else
        bad "$2 không vào được $1"
    fi
}
deny_db() {    # db role password : role KHÔNG được vào db của service khác
    if docker compose exec -T -e PGPASSWORD="$3" postgres psql -h localhost -U "$2" -d "$1" -tAc "SELECT 1" >/dev/null 2>&1; then
        bad "$2 vào được $1 (đáng lẽ bị chặn)"
    else
        ok "$2 bị chặn khi vào $1"
    fi
}
check_db user_db         user_svc         "$USER_DB_PASSWORD"
check_db course_db       course_svc       "$COURSE_DB_PASSWORD"
check_db enrollment_db   enrollment_svc   "$ENROLLMENT_DB_PASSWORD"
check_db progress_db     progress_svc     "$PROGRESS_DB_PASSWORD"
check_db assessment_db   assessment_svc   "$ASSESSMENT_DB_PASSWORD"
check_db notification_db notification_svc "$NOTIFICATION_DB_PASSWORD"
deny_db  course_db       user_svc         "$USER_DB_PASSWORD"

echo "== Redis =="
if docker compose exec -T redis redis-cli ping 2>/dev/null | grep -q PONG; then ok "PING"; else bad "PING"; fi

echo "== Kafka =="
topics=$(docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list 2>/dev/null)
for t in $(grep -v '^#' infra/kafka/topics.txt | grep -v '^[[:space:]]*$' | awk '{print $1}'); do
    echo "$topics" | grep -qx "$t" && ok "topic $t" || bad "thiếu topic $t"
done

echo
if [ "$fail" -eq 0 ]; then echo "Hạ tầng OK"; else echo "Có lỗi, xem log: docker compose logs"; fi
exit "$fail"
