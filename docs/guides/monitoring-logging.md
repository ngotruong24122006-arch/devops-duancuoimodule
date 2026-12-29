# Giám sát và log tập trung

```bash
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d
```
- Prometheus (`127.0.0.1:9090`) thu `/actuator/prometheus` của 9 service mỗi 15 giây; luật cảnh báo trong `infra/monitoring/prometheus/alerts.yml` (service down, 5xx > 5%, p95 > 1.5 giây, heap > 90%, circuit breaker mở). Chưa có Alertmanager nên cảnh báo xem ở Prometheus > Alerts.
- Grafana (`127.0.0.1:3000`, tài khoản trong `.env`) có sẵn dashboard "OLP - Tổng quan dịch vụ".
- Log: profile `prod` ghi JSON một dòng (mật khẩu, token, header Authorization được che), Docker driver `fluentd` chuyển sang Fluent Bit, vào Elasticsearch index `olp-logs-YYYY.MM.DD`. Kibana (`127.0.0.1:5601`): tạo Data View `olp-logs-*`, lọc theo `correlationId` để lần theo một request qua nhiều service.
- Truy cập từ xa: `ssh -L 3000:127.0.0.1:3000 -L 5601:127.0.0.1:5601 user@vps`.
- Elasticsearch chạy KHÔNG bật xpack security vì chỉ bind localhost trong mạng nội bộ Docker; nếu mở ra ngoài phải bật bảo mật trước.
- Dọn log cũ: `./scripts/es-cleanup.sh 14`. Actuator chỉ mở `health`, `info`, `prometheus` và nginx chặn `/actuator`.
