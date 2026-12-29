# Docker

- Mỗi service có `Dockerfile` đa tầng (build bằng Gradle trong `eclipse-temurin:21-jdk-alpine`, chạy bằng JRE Alpine, user không phải root). Build context là thư mục gốc repo: `docker build -f user-service/Dockerfile -t olp/user-service .`
- `docker-compose.yml`: hạ tầng (postgres, redis, kafka, kafka-init) + 9 service. Thứ tự khởi động bằng `depends_on` + healthcheck: config-server → discovery-server → các service. Chỉ gateway mở cổng, bind `127.0.0.1:8080`; Postgres/Redis/Kafka cũng chỉ bind `127.0.0.1`.
- Image lấy từ `${IMAGE_PREFIX}/<service>:${IMAGE_TAG}`; `IMAGE_PREFIX=olp` thì build tại chỗ, đặt thành `ghcr.io/<owner>/olp` để kéo từ GHCR.
- Giới hạn bộ nhớ: mỗi service 512 MB (config/discovery 384 MB). Cả stack cần khoảng 5-6 GB RAM, thêm khoảng 2.5 GB nếu bật monitoring.
- Không bao giờ chạy `docker compose down -v` trên môi trường có dữ liệu thật: lệnh đó xóa volume database.
