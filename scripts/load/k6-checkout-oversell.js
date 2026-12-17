/**
 * k6 Load & Concurrency Overselling Test (Spec v2.1 Section 15 / TC-59)
 * Usage:
 *   k6 run -e API_BASE=http://127.0.0.1:8080 -e PRODUCT_ID=<uuid> scripts/load/k6-checkout-oversell.js
 */
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  scenarios: {
    browse_catalog: {
      executor: 'constant-vus',
      vus: 10,
      duration: '15s',
      exec: 'browseCatalog',
    },
    concurrent_checkout_burst: {
      executor: 'per-vu-iterations',
      vus: 20,
      iterations: 1,
      startTime: '2s',
      exec: 'concurrentCheckout',
    },
  },
  thresholds: {
    'http_req_duration{endpoint:catalog}': ['p(95)<500'],
  },
};

const API_BASE = __ENV.API_BASE || 'http://127.0.0.1:8080';
const PRODUCT_ID = __ENV.PRODUCT_ID || '';

export function browseCatalog() {
  const res = http.get(`${API_BASE}/api/v1/catalog/products?size=12`, {
    tags: { endpoint: 'catalog' },
  });
  check(res, {
    'catalog status 200': (r) => r.status === 200,
  });
  sleep(0.5);
}

export function concurrentCheckout() {
  if (!PRODUCT_ID) {
    return;
  }
  const payload = JSON.stringify({
    customerName: `Load Buyer ${__VU}`,
    customerEmail: `buyer${__VU}@loadtest.eg`,
    customerPhone: '01001234567',
    shippingCity: 'Cairo',
    shippingAddress: 'Test Street 1',
    paymentMethod: 'COD',
    items: [{ productId: PRODUCT_ID, quantity: 1 }],
  });

  const res = http.post(`${API_BASE}/api/v1/orders`, payload, {
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': `k6-vu-${__VU}-${Date.now()}`,
    },
    tags: { endpoint: 'checkout' },
  });

  check(res, {
    'order either created (201) or cleanly rejected for stock/rate (409/429)': (r) =>
      r.status === 201 || r.status === 409 || r.status === 429,
  });
}