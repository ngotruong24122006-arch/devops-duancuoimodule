#!/bin/sh
# Tạo topic nếu chưa có (idempotent). Chạy trong container apache/kafka.
set -eu
BOOTSTRAP="${KAFKA_BOOTSTRAP_SERVERS:-kafka:9092}"
KT=/opt/kafka/bin/kafka-topics.sh

grep -v '^#' /scripts/topics.txt | grep -v '^[[:space:]]*$' | while read -r name partitions; do
    "$KT" --bootstrap-server "$BOOTSTRAP" --create --if-not-exists \
        --topic "$name" --partitions "$partitions" --replication-factor 1
done

echo "Danh sách topic hiện có:"
"$KT" --bootstrap-server "$BOOTSTRAP" --list
