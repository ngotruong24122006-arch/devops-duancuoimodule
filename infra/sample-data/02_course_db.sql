-- DB: course_db. instructor_id tham chieu users 101 (gv_minh), 102 (gv_lan) trong user_db.
INSERT INTO categories (id, name, description, created_at) VALUES
(101,'Lap trinh','Cac khoa hoc lap trinh',now()),
(102,'Co so du lieu','SQL, NoSQL, toi uu truy van',now()),
(103,'Thiet ke','UI/UX va do hoa',now())
ON CONFLICT DO NOTHING;

INSERT INTO courses (id, title, description, instructor_id, category_id, thumbnail_url, status, created_at, updated_at, published_at) VALUES
(1001,'Java Spring Boot tu co ban den nang cao','Xay dung REST API voi Spring Boot, JPA, Security.',101,101,NULL,'PUBLISHED',now(),now(),now()),
(1002,'PostgreSQL thuc chien','Thiet ke schema, index, truy van nang cao.',101,102,NULL,'PUBLISHED',now(),now(),now()),
(1003,'UI/UX cho nguoi moi bat dau','Nguyen tac thiet ke giao dien.',102,103,NULL,'PUBLISHED',now(),now(),now()),
(1004,'Apache Kafka can ban','Khoa hoc dang soan (DRAFT).',102,101,NULL,'DRAFT',now(),now(),NULL),
(1005,'jQuery (da luu tru)','Khoa hoc cu (ARCHIVED).',101,101,NULL,'ARCHIVED',now(),now(),now())
ON CONFLICT DO NOTHING;

INSERT INTO sections (id, course_id, title, position) VALUES
(2001,1001,'Phan 1: Nhap mon',1),
(2002,1001,'Phan 2: REST API',2),
(2003,1002,'Phan 1: Nen tang',1),
(2004,1003,'Phan 1: Nguyen tac',1),
(2005,1004,'Phan 1: Gioi thieu',1)
ON CONFLICT DO NOTHING;

INSERT INTO lessons (id, section_id, course_id, title, type, content, video_url, duration_minutes, position, preview, created_at, updated_at) VALUES
(3001,2001,1001,'Gioi thieu Spring Boot','VIDEO',NULL,'https://example.com/video/sb-intro.mp4',12,1,true,now(),now()),
(3002,2001,1001,'Cai dat moi truong','TEXT','Cai JDK 21, IntelliJ, Docker.',NULL,8,2,false,now(),now()),
(3003,2001,1001,'Project dau tien','VIDEO',NULL,'https://example.com/video/sb-first.mp4',15,3,false,now(),now()),
(3004,2002,1001,'Controller va DTO','VIDEO',NULL,'https://example.com/video/sb-controller.mp4',20,1,false,now(),now()),
(3005,2002,1001,'Validation va xu ly loi','DOCUMENT','Tai lieu PDF kem theo.',NULL,18,2,false,now(),now()),
(3006,2003,1002,'Kien truc PostgreSQL','VIDEO',NULL,'https://example.com/video/pg-arch.mp4',14,1,true,now(),now()),
(3007,2003,1002,'Kieu du lieu va rang buoc','TEXT','CHECK, UNIQUE, FK.',NULL,10,2,false,now(),now()),
(3008,2003,1002,'Index va EXPLAIN','VIDEO',NULL,'https://example.com/video/pg-index.mp4',22,3,false,now(),now()),
(3009,2004,1003,'Bo cuc va khoang trang','TEXT','Luoi 8px, can le.',NULL,9,1,true,now(),now()),
(3010,2004,1003,'Mau sac va chu','VIDEO',NULL,'https://example.com/video/ux-color.mp4',16,2,false,now(),now()),
(3011,2005,1004,'Kafka la gi','TEXT','Dang soan.',NULL,5,1,false,now(),now())
ON CONFLICT DO NOTHING;

INSERT INTO materials (id, lesson_id, name, url, created_at) VALUES
(4001,3002,'Huong dan cai dat.pdf','https://example.com/files/setup.pdf',now()),
(4002,3005,'Validation cheat sheet.pdf','https://example.com/files/validation.pdf',now()),
(4003,3008,'Bai tap index.sql','https://example.com/files/index-lab.sql',now())
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('categories','id'), (SELECT max(id) FROM categories));
SELECT setval(pg_get_serial_sequence('courses','id'),    (SELECT max(id) FROM courses));
SELECT setval(pg_get_serial_sequence('sections','id'),   (SELECT max(id) FROM sections));
SELECT setval(pg_get_serial_sequence('lessons','id'),    (SELECT max(id) FROM lessons));
SELECT setval(pg_get_serial_sequence('materials','id'),  (SELECT max(id) FROM materials));
