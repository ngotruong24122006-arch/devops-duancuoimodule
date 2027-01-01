# Giám sát và log tập trung

## Triển khai

Trên VPS, lấy Docker Root Dir thực tế (không mặc định rằng Docker luôn dùng `/var/lib/docker`):

```bash
docker info --format '{{.DockerRootDir}}'
```

Đặt giá trị đó vào `DOCKER_ROOT_DIR` trong `.env`, sau đó chạy:

```bash
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml config -q
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d --no-build
```

Fluent Bit đọc `/containers/*/*.log` chỉ-đọc từ Docker Root Dir. Tail offsets và filesystem buffer nằm trong hai named volume riêng; không mount Docker socket. Lần chạy đầu đọc từ đầu các file Docker log còn được giữ lại, tối đa theo rotation hiện tại (`10m` × `3` mỗi container). Không xóa các file log cũ. Khi nâng cấp từ cấu hình Fluentd cũ, tạo lại các application container để Docker áp dụng lại `json-file`; không cần build lại Java:

```bash
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d --no-build --force-recreate \
  config-server discovery-server api-gateway user-service course-service enrollment-service \
  learning-progress-service assessment-service notification-service fluent-bit
```

`container_id` lấy từ thư mục log; với JSON ứng dụng, `container_name` được suy ra từ `serviceName`/`service` và tiền tố Compose `olp-`. Với log không có trường service, giá trị này fallback về ID vì tên Docker chính xác không có trong file json-file và không dùng Docker socket. `source` giữ đường dẫn file nguồn.

Các cổng Elasticsearch và Kibana tiếp tục chỉ bind vào `127.0.0.1`; truy cập từ xa bằng SSH tunnel. Elasticsearch security và Docker logging driver không bị thay đổi. Elasticsearch không có thông tin xác thực trong cấu hình vì chỉ truy cập qua mạng nội bộ Docker, như hiện tại.

## Kiểm thử

Sau khi Elasticsearch chạy trên `olp-net`, chạy integration test bằng Python 3:

```bash
python3 -m unittest discover -s tests/logging -v
```

Test tạo log Docker JSON fixture từ nhiều container, kiểm tra truy vấn trace/metadata/stack trace và restart Fluent Bit để xác nhận offset không gửi lặp; dữ liệu test dùng index prefix ngẫu nhiên và được dọn sau khi chạy. Nếu Docker daemon, Elasticsearch hoặc network chưa sẵn sàng, integration test sẽ skip.

## Kiểm tra log

```bash
docker logs olp-user-service --since 2m
docker logs olp-fluent-bit --since 2m
curl -fsS -X POST 'http://127.0.0.1:9200/olp-logs-*/_search?pretty' \
  -H 'Content-Type: application/json' \
  -d '{"query":{"term":{"traceId.keyword":"TRACE_ID_MOI"}}}'
```

Trong Kibana (`http://127.0.0.1:5601`), tạo **Data View** `olp-logs-*`, chọn `@timestamp` làm time field rồi tìm:

```text
traceId : "TRACE_ID_MOI"
```

Các ứng dụng tải `olp.environment` từ Config Server: profile `prod` đặt `production`, còn Logback dùng `local` làm mặc định khi thuộc tính chưa được cấu hình. `serviceName` được bổ sung ở Fluent Bit từ trường Logstash `service` hiện có, không cần rebuild service Java.

## Rollback

Rollback commit triển khai cấu hình logging để khôi phục overlay Fluentd/configuration trước đó, sau đó tạo lại application containers bằng cùng lệnh `docker compose ... up -d --no-build --force-recreate` ở trên. Các named volume chứa offset/buffer có thể được giữ nguyên; không xóa volumes hoặc Elasticsearch indices trong quá trình rollback.

Prometheus (`127.0.0.1:9090`) thu thập metrics, Grafana (`127.0.0.1:3000`) cung cấp dashboard. Dọn log Elasticsearch cũ bằng `./scripts/es-cleanup.sh 14` chỉ khi được vận hành viên yêu cầu.
