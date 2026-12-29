# Du lieu mau (chi dung de TEST)

Mat khau **tat ca** tai khoan mau: `Passw0rd1`  (admin lay tu `.env`: ADMIN_USERNAME / ADMIN_PASSWORD)

| Username | Vai tro | Ghi chu |
|---|---|---|
| gv_minh (101) | INSTRUCTOR | khoa 1001, 1002, 1005 |
| gv_lan (102) | INSTRUCTOR | khoa 1003, 1004 |
| hv_an (201) | STUDENT | 1001 tien do 60%, 1002 hoan thanh |
| hv_binh (202) | STUDENT | 1001 20%, bai test truot (33%) |
| hv_chi (203) | STUDENT | 1001 hoan thanh, bai test dat 100% |
| hv_dung (204) | STUDENT | huy dang ky 1001 |
| hv_em (205) | STUDENT | moi dang ky 1001, chua hoc |
| hv_khoa (206) | STUDENT | bi LOCKED (thu dang nhap se bi tu choi) |

## Cach nap (pgAdmin hoac psql)
Phai khoi dong stack it nhat 1 lan de Flyway tao bang. Moi file chay tren **dung database** cua no, theo thu tu:

| File | Database |
|---|---|
| 01_user_db.sql | user_db |
| 02_course_db.sql | course_db |
| 03_enrollment_db.sql | enrollment_db |
| 04_progress_db.sql | progress_db |
| 05_assessment_db.sql | assessment_db |
| 06_notification_db.sql | notification_db |

pgAdmin: chuot phai database -> Query Tool -> mo file -> F5.
Script tu dong: `bash scripts/seed-sample-data.sh` (Git Bash/Linux) hoac `.\scripts\seed-sample-data.ps1` (PowerShell). Doc user/mat khau tu `.env`, container `olp-postgres`.

Chay lai nhieu lan an toan (`ON CONFLICT DO NOTHING`). File khong xoa du lieu cua ban.
ID mau bat dau tu 101/1001/... nen khong dung ID admin tu tao va du lieu Postman (sequence da duoc dat lai).
Khong chen outbox_events (tranh phat su kien Kafka gia).
