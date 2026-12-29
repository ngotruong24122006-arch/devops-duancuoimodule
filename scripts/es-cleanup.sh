#!/usr/bin/env bash
# Xóa các index log Elasticsearch (olp-logs-YYYY.MM.DD) cũ hơn N ngày để khỏi đầy ổ đĩa. Chỉ đụng tới log.
#   ./scripts/es-cleanup.sh [số_ngày_giữ=14]
set -euo pipefail
KEEP="${1:-14}"
ES="${ES_URL:-http://127.0.0.1:9200}"
CUTOFF="$(date -u -d "-${KEEP} days" +%Y.%m.%d)"
curl -fsS "$ES/_cat/indices/olp-logs-*?h=index" | sort | while read -r idx; do
    day="${idx#olp-logs-}"
    if [[ "$day" < "$CUTOFF" ]]; then
        echo ">> Xóa index log cũ: $idx"
        curl -fsS -X DELETE "$ES/$idx" > /dev/null
    fi
done
