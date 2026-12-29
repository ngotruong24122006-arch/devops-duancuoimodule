# CI/CD (GitHub Actions) - mỗi service một workflow

Theo mẫu `ci_cd-order-service.yml`: mỗi service có file `.github/workflows/ci_cd-<service>.yml` gồm 3 giai đoạn.

| Giai đoạn | Việc làm |
|---|---|
| `check-changes` | `dorny/paths-filter` kiểm tra service có thay đổi không |
| `ci` | JDK 21, `./gradlew :<service>:test`, build image bằng `<service>/Dockerfile` và đẩy `ghcr.io/<owner>/olp/<service>` (tag `latest` và Git SHA; PR thì không đẩy) |
| `cd` | SSH vào VPS bằng `appleboy/ssh-action`, `git reset --hard`, `docker compose pull <service>`, `docker compose up -d --no-build <service>` |

Workflow chỉ chạy khi đổi `<service>/**`, `build.gradle`, `settings.gradle`, `gradle/**`. 6 service dùng `common-web` còn chạy khi đổi `common-web/**`. `ci_cd-common-web.yml` chỉ chạy test thư viện. `ci.yml` kiểm tra script, compose và quét Trivy khi đổi hạ tầng.

## Cần đặt trên GitHub (chỉ khi bật deploy)
- Variable: `ENABLE_DEPLOY=true` (không đặt thì job `cd` bị bỏ qua, đây là chốt an toàn thêm so với mẫu).
- Secrets: `VPS_HOST`, `VPS_USERNAME`, `VPS_SSH_KEY`; tùy chọn `VPS_PORT` (mặc định 22), `DEPLOY_PATH` (mặc định `olp`, thư mục dự án đã clone sẵn trên VPS). `GHCR_TOKEN` + `GHCR_USERNAME` là tùy chọn: không đặt thì VPS đăng nhập GHCR bằng `GITHUB_TOKEN` của lần chạy (chỉ dùng được trong lúc deploy).
- Settings > Actions > General > Workflow permissions: Read and write.

## Chuẩn bị trên VPS
- Clone repo vào `DEPLOY_PATH`, tạo file `.env` (không nằm trong git) và đặt `IMAGE_PREFIX=ghcr.io/<owner-viết-thường>/olp`, `IMAGE_TAG=latest`.
- Cài Docker + Compose v2.

Chưa chạy thử trên GitHub Actions; YAML đã được kiểm tra cú pháp.
