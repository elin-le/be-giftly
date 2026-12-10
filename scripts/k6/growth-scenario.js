import http from 'k6/http';
import { check, sleep } from 'k6';

const baseUrl = __ENV.BASE_URL || 'http://host.docker.internal:8080';
const targetVUs = Number(__ENV.TARGET_VUS || 50);
const rampDuration = __ENV.RAMP_DURATION || '15s';
const holdDuration = __ENV.HOLD_DURATION || '30s';

if (!Number.isInteger(targetVUs) || targetVUs < 1 || targetVUs > 500) {
  throw new Error('TARGET_VUS must be an integer between 1 and 500');
}

export const options = {
  scenarios: {
    userGrowth: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: rampDuration, target: targetVUs },
        { duration: holdDuration, target: targetVUs },
        { duration: rampDuration, target: 0 },
      ],
      gracefulRampDown: '10s',
    },
  },
  thresholds: {
    checks: ['rate>0.99'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const products = http.get(`${baseUrl}/api/products?pageSize=20`, {
    tags: { endpoint: 'products' },
  });
  check(products, { 'GET /api/products returns 200': (response) => response.status === 200 });

  if (__ITER % 5 === 0) {
    const categories = http.get(`${baseUrl}/api/categories`, {
      tags: { endpoint: 'categories' },
    });
    check(categories, { 'GET /api/categories returns 200': (response) => response.status === 200 });
  }

  sleep(2);
}