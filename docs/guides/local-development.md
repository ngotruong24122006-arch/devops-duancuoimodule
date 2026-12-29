# Phát triển trên máy

Yêu cầu: JDK 21, Docker + Compose v2.

## Cách 1: chạy tất cả trong Docker
```bash
cp .env.example .env     # đổi CHANGE_ME
docker compose up -d --build
docker compose ps        # chờ các service healthy
./scripts/smoke-test.sh
```

## Cách 2: hạ tầng trong Docker, service chạy bằng IDE/Gradle
```bash
docker compose up -d postgres redis kafka kafka-init
export CONFIG_SERVER_USER=config CONFIG_SERVER_PASSWORD=... EUREKA_USER=eureka EUREKA_PASSWORD=...
export INTERNAL_SECRET=... JWT_SECRET=... REDIS_PASSWORD=... DB_PASSWORD=<mật khẩu DB của service đó>
./gradlew :config-server:bootRun      # rồi :discovery-server, :user-service, ... :api-gateway
```
`config-repo/` chứa cấu hình không bí mật (URL DB dạng `localhost:5432`, Kafka `localhost:29092`); bí mật luôn lấy từ biến môi trường.
Admin đầu tiên được tạo khi `ADMIN_PASSWORD` có giá trị lúc user-service khởi động.
