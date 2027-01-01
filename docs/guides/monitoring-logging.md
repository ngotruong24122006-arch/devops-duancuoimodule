# Giám sát và log tập trung

## Triển khai

Trên VPS, lấy Docker Root Dir thực tế (không mặc định rằng Docker luôn dùng `/var/lib/docker`):

```bash
docker info --format '{{.DockerRootDir}}'
```

Export giá trị cho phiên triển khai hiện tại; `.env` không cần chỉnh sửa:

```bash
export DOCKER_ROOT_DIR="$(docker info --format '{{.DockerRootDir}}')"
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml config -q
```

Fluent Bit đọc `/containers/*/*.log` chỉ-đọc từ Docker Root Dir. Tail offsets và filesystem buffer nằm trong hai named volume riêng; không mount Docker socket. `Write_Operation index` kết hợp `Generate_ID On` khiến retry cùng ID ghi đè cùng document thay vì lỗi `409` của `create`. Không reset Tail DB hoặc xóa Elasticsearch indices. Fluent Bit cũng bỏ log của chính nó: container hostname Docker (ID rút gọn) được so với ID trong source path.

```bash
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml exec -T config-server \
  sh -c 'curl -fsS -u "$CONFIG_SERVER_USER:$CONFIG_SERVER_PASSWORD" http://localhost:8888/user-service/prod | grep -F "\"olp.environment\":\"production\""'
```

Kiểm tra Config Server trả `olp.environment=production` trước khi restart các ứng dụng. `config-repo/application-prod.yml` cung cấp property cho Config Clients; Compose có một shared Spring environment anchor để cùng giá trị tới cả bootstrap services `config-server` và `discovery-server`, vốn không import cấu hình Config Server. Tất cả 9 Spring containers chạy `docker,prod`. Local không dùng anchor này và Logback vẫn mặc định `local`.

Khi triển khai:

1. `config-server` cần recreate để nhận shared environment; chờ healthcheck healthy.
2. `discovery-server` cần recreate; Eureka sẽ tạm thời mất registry rồi các instance đăng ký lại.
3. Gateway và sáu microservices cần recreate để nhận `OLP_ENVIRONMENT` và nạp lại `application-prod.yml`; từng container sẽ có một lần restart ngắn. Không build lại Java.
4. Fluent Bit cần recreate để nạp `Write_Operation index` và Lua self-filter. Named Tail DB và storage giữ nguyên vì không chạy `down -v` và không đổi volume names.

Chạy service theo thứ tự để tránh đồng loạt khởi động lại; các lệnh này không chạm Elasticsearch:

```bash
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d --no-build --force-recreate config-server
# Chờ config-server healthy rồi:
for service in discovery-server api-gateway user-service course-service enrollment-service learning-progress-service assessment-service notification-service fluent-bit; do
  docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d --no-build --force-recreate "$service" || exit 1
done
```

Các cổng Elasticsearch và Kibana tiếp tục chỉ bind vào `127.0.0.1`; truy cập từ xa bằng SSH tunnel. Không đổi Elasticsearch credentials/security hoặc file `.env`.

`container_id` lấy từ thư mục log; với JSON ứng dụng, `container_name` được suy ra từ `serviceName`/`service` và tiền tố Compose `olp-`. Với log không có trường service, giá trị này fallback về ID vì tên Docker chính xác không có trong file json-file và không dùng Docker socket. `source` giữ đường dẫn file nguồn.

## Kiểm thử

Unit/config tests chạy bằng Python 3. Integration test chỉ chạy khi chỉ định rõ Elasticsearch dùng riêng cho kiểm thử; không chạy nó trên production:

```bash
OLP_TEST_DISPOSABLE_ES=1 \
OLP_TEST_ES_URL=http://127.0.0.1:9200 \
OLP_TEST_ES_HOST=elasticsearch \
OLP_TEST_DOCKER_NETWORK=olp-test-net \
python3 -m unittest discover -s tests/logging -v
```

Integration test gửi fixture Docker JSON, gồm event lặp để xác nhận `index` không trả conflict, kiểm tra metadata/stack trace/nhiều service/self-log filtering rồi restart Fluent Bit để xác nhận offset. Nó tạo index có prefix ngẫu nhiên và **không xóa index hoặc dữ liệu**; chỉ dùng disposable Elasticsearch.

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

Sau restart, `docker logs olp-user-service` phải có `environment=production`; truy vấn `traceId.keyword` trong `olp-logs-*` xác nhận document đến Elasticsearch. `serviceName` được bổ sung ở Fluent Bit từ trường Logstash `service` hiện có.

## Rollback

Rollback commit triển khai cấu hình logging rồi recreate các service đã đổi bằng `docker compose ... up -d --no-build --force-recreate <service>`. Không xóa/reset volumes, Tail DB hoặc Elasticsearch indices.

Prometheus (`127.0.0.1:9090`) thu thập metrics, Grafana (`127.0.0.1:3000`) cung cấp dashboard. Dọn log Elasticsearch cũ bằng `./scripts/es-cleanup.sh 14` chỉ khi được vận hành viên yêu cầu.
