// k6 run -e BASE_URL=http://127.0.0.1:8080 tests/k6/smoke.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  vus: 5,
  duration: '30s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<800'],
  },
};

const BASE = __ENV.BASE_URL || 'http://127.0.0.1:8080';

export default function () {
  const courses = http.get(`${BASE}/course-service/api/courses?size=10`);
  check(courses, { 'courses 200': (r) => r.status === 200 });
  const cats = http.get(`${BASE}/course-service/api/categories`);
  check(cats, { 'categories 200': (r) => r.status === 200 });
  sleep(1);
}
