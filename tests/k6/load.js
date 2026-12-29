// Tải nhẹ có đăng nhập. Cần tài khoản có sẵn:
// k6 run -e BASE_URL=http://127.0.0.1:8080 -e USER=stuXXXX -e PASS=Passw0rd1 tests/k6/load.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 20 },
    { duration: '1m', target: 20 },
    { duration: '20s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<1200'],
  },
};

const BASE = __ENV.BASE_URL || 'http://127.0.0.1:8080';

export function setup() {
  const res = http.post(`${BASE}/user-service/api/auth/login`,
    JSON.stringify({ username: __ENV.USER, password: __ENV.PASS }),
    { headers: { 'Content-Type': 'application/json' } });
  check(res, { 'login 200': (r) => r.status === 200 });
  return { token: res.json('data.accessToken') };
}

export default function (data) {
  const headers = { Authorization: `Bearer ${data.token}` };
  const me = http.get(`${BASE}/user-service/api/users/me`, { headers });
  check(me, { 'me 200': (r) => r.status === 200 });
  const list = http.get(`${BASE}/course-service/api/courses?size=20`);
  check(list, { 'courses 200': (r) => r.status === 200 });
  const notif = http.get(`${BASE}/notification-service/api/notifications/unread-count`, { headers });
  check(notif, { 'notifications 200': (r) => r.status === 200 });
  sleep(1);
}
