#!/usr/bin/env bash
# Kiểm thử luồng nghiệp vụ end-to-end qua gateway (cần curl + jq). Tạo dữ liệu có hậu tố ngẫu nhiên;
# không xóa gì. Chạy được ở máy local lẫn VPS:
#   BASE_URL=http://127.0.0.1:8080 ADMIN_USERNAME=admin ADMIN_PASSWORD=... ./scripts/smoke-test.sh
set -uo pipefail
BASE_URL="${BASE_URL:-http://127.0.0.1:8080}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-}"
command -v jq >/dev/null || { echo "Cần cài jq"; exit 2; }
SFX="$(date +%s)$RANDOM"
PASS=0; FAIL=0

# call METHOD PATH [TOKEN] [BODY]  -> đặt $BODY và $CODE
call() {
    local method="$1" path="$2" token="${3:-}" data="${4:-}"
    local args=(-sS -o /tmp/olp_body.$$ -w '%{http_code}' -X "$method" "$BASE_URL$path" -H 'Content-Type: application/json')
    [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
    [ -n "$data" ] && args+=(-d "$data")
    CODE="$(curl "${args[@]}" || echo 000)"
    BODY="$(cat /tmp/olp_body.$$ 2>/dev/null || true)"
}
check() { # mô tả, thực tế, mong đợi
    if [ "$2" = "$3" ]; then PASS=$((PASS+1)); echo "PASS  $1"; else FAIL=$((FAIL+1)); echo "FAIL  $1 (thực tế=$2, mong đợi=$3)"; fi
}
cleanup() { rm -f /tmp/olp_body.$$; }
trap cleanup EXIT

echo "== Xác thực =="
call POST /user-service/api/auth/register "" "{\"username\":\"ins$SFX\",\"email\":\"ins$SFX@example.com\",\"password\":\"Passw0rd1\",\"fullName\":\"Giang Vien\",\"role\":\"INSTRUCTOR\"}"
check "đăng ký giảng viên" "$CODE" 201
call POST /user-service/api/auth/register "" "{\"username\":\"stu$SFX\",\"email\":\"stu$SFX@example.com\",\"password\":\"Passw0rd1\",\"fullName\":\"Hoc Vien\"}"
check "đăng ký học viên" "$CODE" 201
call POST /user-service/api/auth/register "" "{\"username\":\"stu$SFX\",\"email\":\"other$SFX@example.com\",\"password\":\"Passw0rd1\",\"fullName\":\"Trung\"}"
check "đăng ký trùng username -> 409" "$CODE" 409
call POST /user-service/api/auth/register "" "{\"username\":\"adm$SFX\",\"email\":\"adm$SFX@example.com\",\"password\":\"Passw0rd1\",\"fullName\":\"X\",\"role\":\"ADMIN\"}"
check "không tự đăng ký ADMIN -> 400" "$CODE" 400
call POST /user-service/api/auth/register "" "{\"username\":\"weak$SFX\",\"email\":\"weak$SFX@example.com\",\"password\":\"123\",\"fullName\":\"X\"}"
check "mật khẩu yếu -> 400" "$CODE" 400

call POST /user-service/api/auth/login "" "{\"username\":\"ins$SFX\",\"password\":\"Passw0rd1\"}"
check "đăng nhập giảng viên" "$CODE" 200
INS="$(echo "$BODY" | jq -r '.data.accessToken')"; INS_REFRESH="$(echo "$BODY" | jq -r '.data.refreshToken')"
call POST /user-service/api/auth/login "" "{\"username\":\"stu$SFX@example.com\",\"password\":\"Passw0rd1\"}"
check "đăng nhập học viên bằng email" "$CODE" 200
STU="$(echo "$BODY" | jq -r '.data.accessToken')"
call POST /user-service/api/auth/login "" "{\"username\":\"stu$SFX\",\"password\":\"sai\"}"
check "sai mật khẩu -> 401" "$CODE" 401

call GET /user-service/api/users/me "$STU"
check "xem hồ sơ của mình" "$CODE" 200
call GET /user-service/api/users/me
check "không token -> 401" "$CODE" 401
CODE="$(curl -sS -o /dev/null -w '%{http_code}' "$BASE_URL/user-service/api/users/me" -H 'X-Auth-User-Id: 1' -H 'X-Auth-Roles: ADMIN' -H 'X-Internal-Secret: x')"
check "giả mạo header danh tính -> 401" "$CODE" 401
call GET /user-service/api/users "$STU"
check "học viên xem danh sách user -> 403" "$CODE" 403

call POST /user-service/api/auth/refresh "" "{\"refreshToken\":\"$INS_REFRESH\"}"
check "refresh token" "$CODE" 200
NEW_REFRESH="$(echo "$BODY" | jq -r '.data.refreshToken')"
call POST /user-service/api/auth/refresh "" "{\"refreshToken\":\"$INS_REFRESH\"}"
check "dùng lại refresh token cũ -> 401" "$CODE" 401
call POST /user-service/api/auth/refresh "" "{\"refreshToken\":\"$NEW_REFRESH\"}"
check "sau khi phát hiện dùng lại, token mới cũng bị thu hồi -> 401" "$CODE" 401
call POST /user-service/api/auth/login "" "{\"username\":\"ins$SFX\",\"password\":\"Passw0rd1\"}"
INS="$(echo "$BODY" | jq -r '.data.accessToken')"

echo "== Danh mục & khóa học =="
if [ -n "$ADMIN_PASSWORD" ]; then
    call POST /user-service/api/auth/login "" "{\"username\":\"$ADMIN_USERNAME\",\"password\":\"$ADMIN_PASSWORD\"}"
    check "đăng nhập admin" "$CODE" 200
    ADMIN="$(echo "$BODY" | jq -r '.data.accessToken')"
    call POST /course-service/api/categories "$ADMIN" "{\"name\":\"Lap trinh $SFX\",\"description\":\"Khoa hoc lap trinh\"}"
    check "admin tạo danh mục" "$CODE" 201
    CAT="$(echo "$BODY" | jq -r '.data.id')"
else
    echo "SKIP  (không có ADMIN_PASSWORD) bỏ qua phần admin"
    CAT=""
fi
call POST /course-service/api/categories "$INS" "{\"name\":\"X$SFX\"}"
check "giảng viên tạo danh mục -> 403" "$CODE" 403
call GET /course-service/api/categories
check "xem danh mục công khai" "$CODE" 200

COURSE_BODY="{\"title\":\"Java Spring $SFX\",\"description\":\"Hoc Spring Boot tu co ban\"$( [ -n "$CAT" ] && echo ",\"categoryId\":$CAT" )}"
call POST /course-service/api/courses "$STU" "$COURSE_BODY"
check "học viên tạo khóa học -> 403" "$CODE" 403
call POST /course-service/api/courses "$INS" "$COURSE_BODY"
check "giảng viên tạo khóa học" "$CODE" 201
COURSE="$(echo "$BODY" | jq -r '.data.id')"
call POST "/course-service/api/courses/$COURSE/publish" "$INS"
check "xuất bản khóa chưa có bài học -> 400" "$CODE" 400
call GET "/course-service/api/courses/$COURSE"
check "khóa DRAFT không công khai -> 404" "$CODE" 404
call POST "/course-service/api/courses/$COURSE/sections" "$INS" '{"title":"Chuong 1"}'
check "tạo chương" "$CODE" 201
SECTION="$(echo "$BODY" | jq -r '.data.id')"
call POST "/course-service/api/sections/$SECTION/lessons" "$INS" '{"title":"Bai 1","type":"TEXT","content":"Noi dung bai 1","durationMinutes":10}'
check "tạo bài học 1" "$CODE" 201
LESSON1="$(echo "$BODY" | jq -r '.data.id')"
call POST "/course-service/api/sections/$SECTION/lessons" "$INS" '{"title":"Bai 2","type":"VIDEO","videoUrl":"https://example.com/v.mp4","durationMinutes":20}'
check "tạo bài học 2" "$CODE" 201
LESSON2="$(echo "$BODY" | jq -r '.data.id')"
call POST "/course-service/api/lessons/$LESSON1/materials" "$INS" '{"name":"Slide","url":"https://example.com/slide.pdf"}'
check "thêm tài liệu" "$CODE" 201
call POST "/course-service/api/courses/$COURSE/publish" "$INS"
check "xuất bản khóa học" "$CODE" 200
call GET "/course-service/api/courses/$COURSE"
check "khóa PUBLISHED xem công khai" "$CODE" 200
call GET "/course-service/api/courses?q=Spring"
check "tìm kiếm khóa học" "$CODE" 200
call GET "/course-service/api/courses/$COURSE/curriculum"
check "xem mục lục" "$CODE" 200
check "mục lục có 2 bài học" "$(echo "$BODY" | jq '[.data.sections[].lessons[]] | length')" 2

echo "== Ghi danh =="
call GET "/course-service/api/lessons/$LESSON1" "$STU"
check "chưa ghi danh xem bài học -> 403" "$CODE" 403
call POST /enrollment-service/api/enrollments "$STU" "{\"courseId\":$COURSE}"
check "ghi danh" "$CODE" 201
call POST /enrollment-service/api/enrollments "$STU" "{\"courseId\":$COURSE}"
check "ghi danh trùng -> 409" "$CODE" 409
call POST /enrollment-service/api/enrollments "$INS" "{\"courseId\":$COURSE}"
check "giảng viên ghi danh -> 403" "$CODE" 403
call GET "/enrollment-service/api/enrollments/check?courseId=$COURSE" "$STU"
check "kiểm tra ghi danh" "$(echo "$BODY" | jq -r '.data.enrolled')" true
call GET /enrollment-service/api/enrollments/my "$STU"
check "danh sách ghi danh của tôi" "$CODE" 200
call GET "/course-service/api/lessons/$LESSON1" "$STU"
check "đã ghi danh xem bài học" "$CODE" 200

echo "== Tiến độ (cần Kafka tạo tiến độ ban đầu, hoặc tự tạo khi hoàn thành bài) =="
call POST "/learning-progress-service/api/progress/lessons/$LESSON1/complete" "$STU"
check "hoàn thành bài 1" "$CODE" 200
check "tiến độ 50%" "$(echo "$BODY" | jq -r '.data.percentComplete')" 50
call POST "/learning-progress-service/api/progress/lessons/$LESSON1/complete" "$STU"
check "hoàn thành lại bài 1 vẫn 50% (idempotent)" "$(echo "$BODY" | jq -r '.data.percentComplete')" 50
call POST "/learning-progress-service/api/progress/lessons/$LESSON2/complete" "$STU"
check "hoàn thành bài 2 -> 100%" "$(echo "$BODY" | jq -r '.data.percentComplete')" 100
call GET "/learning-progress-service/api/progress/courses/$COURSE" "$STU"
check "xem tiến độ khóa học" "$CODE" 200
call GET "/learning-progress-service/api/progress/history?courseId=$COURSE" "$STU"
check "lịch sử học" "$CODE" 200

echo "== Bài kiểm tra =="
call POST /assessment-service/api/assessments "$INS" "{\"courseId\":$COURSE,\"title\":\"Kiem tra cuoi khoa\",\"durationMinutes\":30,\"maxAttempts\":2,\"passingPercent\":50}"
check "tạo bài kiểm tra" "$CODE" 201
ASM="$(echo "$BODY" | jq -r '.data.id')"
call POST "/assessment-service/api/assessments/$ASM/publish" "$INS"
check "xuất bản đề rỗng -> 400" "$CODE" 400
call POST "/assessment-service/api/assessments/$ASM/questions" "$INS" '{"text":"1+1=?","type":"SINGLE_CHOICE","points":10,"options":[{"text":"1","correct":false},{"text":"2","correct":true},{"text":"3","correct":false}]}'
check "thêm câu hỏi" "$CODE" 201
Q1="$(echo "$BODY" | jq -r '.data.id')"; Q1_OK="$(echo "$BODY" | jq -r '.data.options[] | select(.correct==true) | .id')"
call POST "/assessment-service/api/assessments/$ASM/publish" "$INS"
check "xuất bản bài kiểm tra" "$CODE" 200
call POST "/assessment-service/api/assessments/$ASM/attempts" "$INS"
check "giảng viên làm bài -> 403" "$CODE" 403
call POST "/assessment-service/api/assessments/$ASM/attempts" "$STU"
check "học viên bắt đầu làm bài" "$CODE" 201
ATT="$(echo "$BODY" | jq -r '.data.id')"
check "đề của học viên không lộ đáp án" "$(echo "$BODY" | jq '[.data.questions[].options[] | select(.correct != null)] | length')" 0
call POST "/assessment-service/api/attempts/$ATT/submit" "$STU" "{\"answers\":[{\"questionId\":$Q1,\"optionIds\":[$Q1_OK]}]}"
check "nộp bài" "$CODE" 200
check "đạt 100%" "$(echo "$BODY" | jq -r '.data.percent')" 100
call POST "/assessment-service/api/attempts/$ATT/submit" "$STU" "{\"answers\":[]}"
check "nộp lại trả kết quả cũ (idempotent)" "$(echo "$BODY" | jq -r '.data.percent')" 100

echo "== Thông báo (bất đồng bộ qua Kafka, chờ tối đa 40 giây) =="
UNREAD=0
for _ in $(seq 1 20); do
    call GET /notification-service/api/notifications/unread-count "$STU"
    UNREAD="$(echo "$BODY" | jq -r '.data.unread // 0')"
    [ "$UNREAD" -ge 2 ] 2>/dev/null && break
    sleep 2
done
check "học viên nhận được thông báo (>=2)" "$([ "$UNREAD" -ge 2 ] 2>/dev/null && echo ok || echo "chỉ có $UNREAD")" ok
call GET /notification-service/api/notifications/me "$STU"
check "danh sách thông báo" "$CODE" 200
call POST /notification-service/api/notifications/read-all "$STU"
check "đánh dấu đã đọc tất cả" "$CODE" 200
call GET /notification-service/api/notifications/unread-count "$STU"
check "hết thông báo chưa đọc" "$(echo "$BODY" | jq -r '.data.unread')" 0

echo
echo "Kết quả: $PASS đạt, $FAIL lỗi"
[ "$FAIL" -eq 0 ]
