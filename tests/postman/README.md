# Postman - kiểm thử nghiệp vụ OLP

1. Postman → Import cả 2 file: `OLP.postman_collection.json` và `OLP-local.postman_environment.json`.
2. Chọn environment **OLP local**, điền `adminPassword` (giá trị `ADMIN_PASSWORD` trong `.env`), kiểm tra `baseUrl` (mặc định `http://localhost:8080`).
3. Chuột phải collection → **Run collection**, giữ nguyên thứ tự, bấm Run. Mỗi request có test (`pm.test`) kiểm tra mã trả về và dữ liệu.

Nội dung (141 request, 11 nhóm): đăng ký/đăng nhập/refresh xoay vòng, bảo mật gateway (không token, giả mạo header, 403), hồ sơ và đổi mật khẩu, quản trị user (tạo, đổi role, khóa/mở khóa), danh mục, khóa học (DRAFT/PUBLISHED, chương, bài học, tài liệu, archive), ghi danh (trùng, hủy, quyền xem bài), tiến độ (idempotent, 50% -> 100%), bài kiểm tra (câu đơn/nhiều lựa chọn, chấm điểm, hết lượt, không lộ đáp án), thông báo qua Kafka, đăng xuất.

Dữ liệu tạo ra có hậu tố thời gian nên chạy lại nhiều lần được; collection không xóa dữ liệu có sẵn.
Những request có nhiều mã chấp nhận (ví dụ 403/404) là chỗ service có thể trả một trong hai tùy cài đặt.
