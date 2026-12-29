-- DB: user_db  | Mat khau tat ca tai khoan mau: Passw0rd1
-- Chay SAU KHI user-service da khoi dong it nhat 1 lan (Flyway da tao bang). An toan khi chay lai.
INSERT INTO users (id, username, email, password_hash, full_name, phone, avatar_url, role, status, failed_attempts, locked_until, created_at, updated_at) VALUES
(101,'gv_minh','gv.minh@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Nguyen Van Minh','0900000101',NULL,'INSTRUCTOR','ACTIVE',0,NULL,now(),now()),
(102,'gv_lan','gv.lan@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Tran Thi Lan','0900000102',NULL,'INSTRUCTOR','ACTIVE',0,NULL,now(),now()),
(201,'hv_an','hv.an@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Le Hoang An','0900000201',NULL,'STUDENT','ACTIVE',0,NULL,now(),now()),
(202,'hv_binh','hv.binh@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Pham Quoc Binh','0900000202',NULL,'STUDENT','ACTIVE',0,NULL,now(),now()),
(203,'hv_chi','hv.chi@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Vo Thi Chi','0900000203',NULL,'STUDENT','ACTIVE',0,NULL,now(),now()),
(204,'hv_dung','hv.dung@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Do Van Dung','0900000204',NULL,'STUDENT','ACTIVE',0,NULL,now(),now()),
(205,'hv_em','hv.em@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Bui Thi Em','0900000205',NULL,'STUDENT','ACTIVE',0,NULL,now(),now()),
(206,'hv_khoa','hv.khoa@example.com','$2b$10$sM8X3j4m4lTe1I1aTCXEvufImpASemjK.N/Qt3KlwE2mlr/uN9lU6','Hoang Van Khoa (bi khoa)','0900000206',NULL,'STUDENT','LOCKED',0,NULL,now(),now())
ON CONFLICT DO NOTHING;
SELECT setval(pg_get_serial_sequence('users','id'), GREATEST((SELECT max(id) FROM users), 1));
