#!/usr/bin/env bash
# Chay tu dong toan bo collection Postman bang newman (can Node.js).
# Dung: bash scripts/run-postman.sh [local|vps]     (mac dinh: local)
set -euo pipefail
cd "$(dirname "$0")/../tests/postman"
TARGET="${1:-local}"
ENVFILE="OLP-${TARGET}.postman_environment.json"
[ -f "$ENVFILE" ] || { echo "Khong co $ENVFILE (dung: local | vps)"; exit 1; }

ADMIN_PW="${ADMIN_PASSWORD:-$(grep -E '^ADMIN_PASSWORD=' ../../.env 2>/dev/null | cut -d= -f2- || true)}"
[ -n "$ADMIN_PW" ] || { echo "Thieu ADMIN_PASSWORD (dat bien moi truong hoac co .env o thu muc goc)"; exit 1; }

mkdir -p reports
npx --yes -p newman -p newman-reporter-htmlextra newman run OLP.postman_collection.json \
  -e "$ENVFILE" \
  --env-var "adminPassword=$ADMIN_PW" \
  --delay-request 300 \
  --timeout-request 15000 \
  --reporters cli,htmlextra,junit \
  --reporter-htmlextra-export reports/report.html \
  --reporter-junit-export reports/junit.xml \
  || { echo "Co test that bai - xem tests/postman/reports/report.html"; exit 1; }
echo "PASS toan bo. Bao cao: tests/postman/reports/report.html"
