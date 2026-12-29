-- DB: enrollment_db. student_id = users 201..205; course_id = 1001..1003.
INSERT INTO enrollments (id, student_id, course_id, course_title, status, enrolled_at, cancelled_at, completed_at, updated_at) VALUES
(5001,201,1001,'Java Spring Boot tu co ban den nang cao','ACTIVE',   now()-interval '10 days',NULL,NULL,now()),
(5002,202,1001,'Java Spring Boot tu co ban den nang cao','ACTIVE',   now()-interval '8 days', NULL,NULL,now()),
(5003,203,1001,'Java Spring Boot tu co ban den nang cao','COMPLETED',now()-interval '20 days',NULL,now()-interval '2 days',now()),
(5004,204,1001,'Java Spring Boot tu co ban den nang cao','CANCELLED',now()-interval '6 days', now()-interval '5 days',NULL,now()),
(5005,205,1001,'Java Spring Boot tu co ban den nang cao','ACTIVE',   now()-interval '1 day',  NULL,NULL,now()),
(5006,201,1002,'PostgreSQL thuc chien','COMPLETED',now()-interval '15 days',NULL,now()-interval '3 days',now()),
(5007,202,1003,'UI/UX cho nguoi moi bat dau','ACTIVE',now()-interval '4 days',NULL,NULL,now())
ON CONFLICT DO NOTHING;
SELECT setval(pg_get_serial_sequence('enrollments','id'), (SELECT max(id) FROM enrollments));
