# Triển khai lên VPS (bạn tự thực hiện)

Repo chỉ cung cấp file; không có bước nào tự SSH, đổi DNS, mở firewall hay ghi đè hệ thống đang chạy.

1. Máy chủ Linux có Docker + Compose v2, tối thiểu 8 GB RAM nếu bật monitoring.
2. Lấy mã: `git clone` repo vào thư mục (vd. `/opt/olp`); `cp .env.example .env`, đổi mọi `CHANGE_ME`, `CORS_ALLOWED_ORIGINS` = origin frontend thật, `IMAGE_PREFIX=ghcr.io/<owner>/olp`.
3. Đăng nhập GHCR nếu image private: `docker login ghcr.io`.
4. `./scripts/deploy.sh <image-tag>` (tag là Git SHA đã được CD đẩy lên). Script chờ gateway khỏe, nếu lỗi tự quay về tag trước.
5. Nginx + HTTPS: xem `deploy/nginx/README.md` (thay `YOUR_DOMAIN`). Gateway chỉ lắng nghe `127.0.0.1:8080`.
6. Firewall: chỉ mở 22, 80, 443 (việc của bạn trên VPS). Các cổng 5432/6379/29092/9090/3000/9200/5601 chỉ bind localhost, dùng SSH tunnel để truy cập.
7. Kiểm tra: `BASE_URL=https://YOUR_DOMAIN ADMIN_PASSWORD=... ./scripts/smoke-test.sh` (script tạo dữ liệu thử có hậu tố ngẫu nhiên).
8. Đặt cron sao lưu: `0 2 * * * cd /opt/olp && ./scripts/backup.sh`.
