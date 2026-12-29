-- DB: notification_db. event_id la chuoi co dinh nen chay lai khong bi trung.
INSERT INTO notifications (id, event_id, user_id, type, title, message, course_id, read_at, created_at, email_status, email_attempts) VALUES
(10001,'seed-evt-0001',201,'ENROLLMENT_CREATED','Dang ky thanh cong','Ban da dang ky khoa Java Spring Boot.',1001,now()-interval '9 days',now()-interval '10 days','NOT_REQUIRED',0),
(10002,'seed-evt-0002',101,'NEW_STUDENT','Hoc vien moi','Le Hoang An vua dang ky khoa Java Spring Boot.',1001,NULL,now()-interval '10 days','NOT_REQUIRED',0),
(10003,'seed-evt-0003',203,'COURSE_COMPLETED','Hoan thanh khoa hoc','Chuc mung ban hoan thanh khoa Java Spring Boot.',1001,NULL,now()-interval '2 days','NOT_REQUIRED',0),
(10004,'seed-evt-0004',203,'ASSESSMENT_GRADED','Da cham diem','Bai Kiem tra Spring Boot co ban: 100% - DAT.',1001,NULL,now()-interval '3 days','NOT_REQUIRED',0),
(10005,'seed-evt-0005',202,'ASSESSMENT_GRADED','Da cham diem','Bai Kiem tra Spring Boot co ban: 33% - CHUA DAT.',1001,NULL,now()-interval '2 days','NOT_REQUIRED',0),
(10006,'seed-evt-0006',204,'ENROLLMENT_CANCELLED','Da huy dang ky','Ban da huy khoa Java Spring Boot.',1001,NULL,now()-interval '5 days','NOT_REQUIRED',0)
ON CONFLICT DO NOTHING;
SELECT setval(pg_get_serial_sequence('notifications','id'), (SELECT max(id) FROM notifications));
