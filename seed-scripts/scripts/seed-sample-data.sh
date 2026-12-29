#!/usr/bin/env bash
# Nap du lieu mau (infra/sample-data/*.sql) vao Postgres cua du an. CHI DUNG DE TEST.
# Dung: bash scripts/seed-sample-data.sh        (chay tu thu muc goc du an, stack da len it nhat 1 lan)
set -euo pipefail
cd "$(dirname "$0")/.."

CONTAINER="${PG_CONTAINER:-olp-postgres}"
[ -f .env ] || { echo "Khong thay .env"; exit 1; }
PGUSER_="$(grep -E '^POSTGRES_USER=' .env | cut -d= -f2-)"
PGPASS_="$(grep -E '^POSTGRES_PASSWORD=' .env | cut -d= -f2-)"

docker ps --format '{{.Names}}' | grep -qx "$CONTAINER" || { echo "Container $CONTAINER chua chay. Chay: docker compose up -d postgres"; exit 1; }

run() {  # $1=database  $2=file
  echo ">> $2 -> $1"
  docker exec -i -e PGPASSWORD="$PGPASS_" "$CONTAINER" \
    psql -v ON_ERROR_STOP=1 -q -U "$PGUSER_" -d "$1" < "infra/sample-data/$2"
}

run user_db         01_user_db.sql
run course_db       02_course_db.sql
run enrollment_db   03_enrollment_db.sql
run progress_db     04_progress_db.sql
run assessment_db   05_assessment_db.sql
run notification_db 06_notification_db.sql
echo "XONG. Dang nhap thu: hv_an / Passw0rd1"
