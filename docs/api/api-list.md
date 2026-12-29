# Danh sách API (qua gateway)

URL đầy đủ có tiền tố service-id: `/user-service/api/...`, `/course-service/api/...`, `/enrollment-service/api/...`, `/learning-progress-service/api/...`, `/assessment-service/api/...`, `/notification-service/api/...`. Các bảng dưới chỉ ghi phần sau `/api`.

Quy ước: `P` công khai · `A` cần đăng nhập · `S` STUDENT · `I` INSTRUCTOR · `AD` ADMIN. Phản hồi của các service nghiệp vụ dạng `{success, message, data, error, timestamp}`; user-service và gateway dùng khuôn của dự án mẫu `{success, message, data, errors:{timestamp, errors}, status}`. Đăng nhập gửi `{username, password}` (username có thể là email). Phân trang: `?page=0&size=20`.

## Xác thực (user-service)
| Method | Đường dẫn | Quyền |
|---|---|---|
| POST | /auth/register | P (role STUDENT mặc định hoặc INSTRUCTOR) |
| POST | /auth/login | P (username hoặc email) |
| POST | /auth/refresh | P |
| POST | /auth/logout | A |

## Người dùng
| Method | Đường dẫn | Quyền |
|---|---|---|
| GET, PUT | /users/me | A |
| PUT | /users/me/password | A |
| GET | /users?q&role&status | AD |
| GET, PUT | /users/{id} | AD |
| POST | /users | AD |
| PUT | /users/{id}/role, /users/{id}/status | AD |

## Khóa học (course-service)
| Method | Đường dẫn | Quyền |
|---|---|---|
| GET | /categories, /categories/{id} | P |
| POST, PUT, DELETE | /categories, /categories/{id} | AD |
| GET | /courses?q&categoryId | P (chỉ PUBLISHED) |
| GET | /courses/{id}, /courses/{id}/curriculum | P (DRAFT chỉ chủ sở hữu/AD) |
| GET | /courses/mine | I, AD |
| POST, PUT, DELETE | /courses, /courses/{id} | I, AD (chủ sở hữu) |
| POST | /courses/{id}/publish, /courses/{id}/archive | I, AD |
| POST | /courses/{id}/sections | I, AD |
| PUT, DELETE | /sections/{id} | I, AD |
| POST | /sections/{id}/lessons | I, AD |
| GET | /lessons/{id}, /lessons/{id}/materials | A (chủ sở hữu, bài xem thử, hoặc đã ghi danh) |
| PUT, DELETE | /lessons/{id} | I, AD |
| POST | /lessons/{id}/materials | I, AD |
| DELETE | /materials/{id} | I, AD |

## Ghi danh (enrollment-service)
| Method | Đường dẫn | Quyền |
|---|---|---|
| POST | /enrollments `{courseId}` | S (409 nếu đã ghi danh) |
| GET | /enrollments/my?status | S |
| GET | /enrollments/check?courseId | S |
| POST | /enrollments/{id}/cancel | S |
| GET | /enrollments/course/{courseId} | I (chủ khóa), AD |

## Tiến độ (learning-progress-service, S)
| Method | Đường dẫn |
|---|---|
| POST | /progress/lessons/{lessonId}/view |
| POST | /progress/lessons/{lessonId}/complete |
| GET | /progress/courses/{courseId}, /progress/my, /progress/history?courseId |

## Bài kiểm tra (assessment-service)
| Method | Đường dẫn | Quyền |
|---|---|---|
| POST | /assessments | I, AD |
| GET | /assessments/course/{courseId}, /assessments/{id} | A (học viên: đã ghi danh, đề đã xuất bản, không lộ đáp án) |
| PUT, DELETE | /assessments/{id} | I, AD (chỉ khi chưa có lượt làm) |
| POST | /assessments/{id}/publish, /unpublish, /questions | I, AD |
| PUT, DELETE | /questions/{id} | I, AD |
| GET | /assessments/{id}/results | I, AD |
| POST | /assessments/{id}/attempts | S (bắt đầu; còn lượt đang mở thì trả lại chính nó) |
| POST | /attempts/{id}/submit `{answers:[{questionId,optionIds}]}` | S (idempotent; quá hạn +30 giây = 0 điểm) |
| GET | /attempts/{id}, /attempts/my | S |

## Thông báo (notification-service, A)
GET `/notifications/me?unreadOnly`, GET `/notifications/unread-count`, POST `/notifications/{id}/read`, POST `/notifications/read-all`.

## Nội bộ (không qua gateway, role SERVICE)
`GET /internal/users/{id}/contact` · `GET /internal/courses/{id}`, `/internal/courses/{id}/lessons`, `/internal/lessons/{id}` · `GET /internal/enrollments/access?studentId&courseId`.
