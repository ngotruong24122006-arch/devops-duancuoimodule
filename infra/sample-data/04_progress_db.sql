-- DB: progress_db. Khop voi enrollment va so bai hoc (1001=5 bai, 1002=3 bai, 1003=2 bai).
INSERT INTO course_progress (student_id, course_id, total_lessons, completed_lessons, percent_complete, started_at, last_activity_at, completed_at) VALUES
(201,1001,5,3,60, now()-interval '9 days', now()-interval '1 day',  NULL),
(202,1001,5,1,20, now()-interval '7 days', now()-interval '2 days', NULL),
(203,1001,5,5,100,now()-interval '19 days',now()-interval '2 days', now()-interval '2 days'),
(201,1002,3,3,100,now()-interval '14 days',now()-interval '3 days', now()-interval '3 days'),
(202,1003,2,0,0,  now()-interval '3 days', now()-interval '3 days', NULL)
ON CONFLICT (student_id, course_id) DO NOTHING;

INSERT INTO lesson_progress (student_id, course_id, lesson_id, view_count, first_viewed_at, last_viewed_at, completed_at) VALUES
(201,1001,3001,2,now()-interval '9 days',now()-interval '8 days',now()-interval '9 days'),
(201,1001,3002,1,now()-interval '8 days',now()-interval '8 days',now()-interval '8 days'),
(201,1001,3003,1,now()-interval '7 days',now()-interval '7 days',now()-interval '7 days'),
(201,1001,3004,1,now()-interval '1 day', now()-interval '1 day', NULL),
(202,1001,3001,1,now()-interval '7 days',now()-interval '7 days',now()-interval '7 days'),
(203,1001,3001,1,now()-interval '19 days',now()-interval '19 days',now()-interval '19 days'),
(203,1001,3002,1,now()-interval '18 days',now()-interval '18 days',now()-interval '18 days'),
(203,1001,3003,1,now()-interval '17 days',now()-interval '17 days',now()-interval '17 days'),
(203,1001,3004,1,now()-interval '5 days', now()-interval '5 days', now()-interval '5 days'),
(203,1001,3005,1,now()-interval '2 days', now()-interval '2 days', now()-interval '2 days'),
(201,1002,3006,1,now()-interval '14 days',now()-interval '14 days',now()-interval '14 days'),
(201,1002,3007,1,now()-interval '10 days',now()-interval '10 days',now()-interval '10 days'),
(201,1002,3008,1,now()-interval '3 days', now()-interval '3 days', now()-interval '3 days')
ON CONFLICT (student_id, lesson_id) DO NOTHING;

-- learning_history khong co unique key: chi them neu bang dang trong (tranh trung khi chay lai)
INSERT INTO learning_history (student_id, course_id, lesson_id, action, occurred_at)
SELECT * FROM (VALUES
(201,1001,NULL::bigint,'ENROLLED',now()-interval '10 days'),
(201,1001,3001::bigint,'LESSON_VIEWED',now()-interval '9 days'),
(201,1001,3001::bigint,'LESSON_COMPLETED',now()-interval '9 days'),
(201,1001,3002::bigint,'LESSON_COMPLETED',now()-interval '8 days'),
(203,1001,NULL::bigint,'ENROLLED',now()-interval '20 days'),
(203,1001,3005::bigint,'LESSON_COMPLETED',now()-interval '2 days'),
(203,1001,NULL::bigint,'COURSE_COMPLETED',now()-interval '2 days')
) v(student_id,course_id,lesson_id,action,occurred_at)
WHERE NOT EXISTS (SELECT 1 FROM learning_history);
