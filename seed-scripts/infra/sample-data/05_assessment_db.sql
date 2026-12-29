-- DB: assessment_db. course_id = 1001 / 1002; created_by = 101 (gv_minh).
INSERT INTO assessments (id, course_id, title, description, duration_minutes, max_attempts, passing_percent, published, created_by, created_at, updated_at) VALUES
(6001,1001,'Kiem tra Spring Boot co ban','3 cau, dat tu 60%.',30,2,60,true,101,now(),now()),
(6002,1002,'Bai tap PostgreSQL (nhap)','Chua cong bo.',20,1,50,false,101,now(),now())
ON CONFLICT DO NOTHING;

INSERT INTO questions (id, assessment_id, text, type, points, position) VALUES
(7001,6001,'Annotation nao khoi dong ung dung Spring Boot?','SINGLE_CHOICE',10,1),
(7002,6001,'Ma HTTP tra ve khi tao moi thanh cong?','SINGLE_CHOICE',10,2),
(7003,6001,'Nhung annotation nao dung de validate DTO?','MULTIPLE_CHOICE',10,3),
(7004,6002,'Index mac dinh cua PostgreSQL la gi?','SINGLE_CHOICE',10,1)
ON CONFLICT DO NOTHING;

INSERT INTO question_options (id, question_id, text, correct) VALUES
(8001,7001,'@Service',false),
(8002,7001,'@SpringBootApplication',true),
(8003,7001,'@Entity',false),
(8004,7001,'@Bean',false),
(8005,7002,'200',false),
(8006,7002,'201',true),
(8007,7002,'404',false),
(8008,7003,'@NotBlank',true),
(8009,7003,'@Size',true),
(8010,7003,'@Autowired',false),
(8011,7003,'@Component',false),
(8012,7004,'B-tree',true),
(8013,7004,'Hash',false)
ON CONFLICT DO NOTHING;

INSERT INTO attempts (id, assessment_id, student_id, attempt_no, status, started_at, deadline_at, submitted_at, score, max_score, percent, passed) VALUES
(9001,6001,203,1,'SUBMITTED',now()-interval '3 days',now()-interval '3 days'+interval '30 minutes',now()-interval '3 days'+interval '20 minutes',30,30,100,true),
(9002,6001,202,1,'SUBMITTED',now()-interval '2 days',now()-interval '2 days'+interval '30 minutes',now()-interval '2 days'+interval '25 minutes',10,30,33,false)
ON CONFLICT DO NOTHING;

-- selected_option_ids: id cach nhau dau phay (dung dinh dang service ghi)
INSERT INTO attempt_answers (id, attempt_id, question_id, selected_option_ids, correct, points_awarded) VALUES
(9101,9001,7001,'8002',true,10),
(9102,9001,7002,'8006',true,10),
(9103,9001,7003,'8008,8009',true,10),
(9104,9002,7001,'8002',true,10),
(9105,9002,7002,'8005',false,0),
(9106,9002,7003,'8008,8010',false,0)
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('assessments','id'),      (SELECT max(id) FROM assessments));
SELECT setval(pg_get_serial_sequence('questions','id'),        (SELECT max(id) FROM questions));
SELECT setval(pg_get_serial_sequence('question_options','id'), (SELECT max(id) FROM question_options));
SELECT setval(pg_get_serial_sequence('attempts','id'),         (SELECT max(id) FROM attempts));
SELECT setval(pg_get_serial_sequence('attempt_answers','id'),  (SELECT max(id) FROM attempt_answers));
