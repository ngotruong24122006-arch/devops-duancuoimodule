#!/usr/bin/env bash
# Nap du lieu mau (infra/sample-data/*.sql) vao Postgres cua du an. CHI DUNG DE TEST.
# Dung: bash scripts/seed-sample-data.sh        (chay tu thu muc goc du an, stack da len it nhat 1 lan)
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"      # thu muc chua infra/sample-data (co the nam long trong thu muc khac)
SQL_DIR="$HERE/infra/sample-data"
# Tim .env: thu muc hien tai, thu muc chua script, roi len cac thu muc cha
ENV_FILE=""
for d in "$PWD" "$HERE" "$HERE/.." "$HERE/../.."; do
  [ -f "$d/.env" ] && { ENV_FILE="$(cd "$d" && pwd)/.env"; break; }
done
[ -n "$ENV_FILE" ] || { echo "Khong thay .env (chay lenh tu thu muc goc du an, noi co file .env)"; exit 1; }
echo "Dung $ENV_FILE"

CONTAINER="${PG_CONTAINER:-olp-postgres}"
PGUSER_="$(grep -E '^POSTGRES_USER=' "$ENV_FILE" | cut -d= -f2-)"
PGPASS_="$(grep -E '^POSTGRES_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)"

docker ps --format '{{.Names}}' | grep -qx "$CONTAINER" || { echo "Container $CONTAINER chua chay. Chay: docker compose up -d postgres"; exit 1; }

run() {  # $1=database  $2=file
  echo ">> $2 -> $1"
  docker exec -i -e PGPASSWORD="$PGPASS_" "$CONTAINER" \
    psql -v ON_ERROR_STOP=1 -q -U "$PGUSER_" -d "$1" < "$SQL_DIR/$2"
}

run user_db         01_user_db.sql
run course_db       02_course_db.sql
run enrollment_db   03_enrollment_db.sql
run progress_db     04_progress_db.sql
run assessment_db   05_assessment_db.sql
run notification_db 06_notification_db.sql
echo "XONG. Dang nhap thu: hv_an / Passw0rd1"
