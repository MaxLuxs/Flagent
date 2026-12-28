/**
 * Evaluation API load test.
 * Targets POST /api/v1/evaluation - the core flag evaluation endpoint.
 * Goal: ~2000 req/s locally; CI/release gates p95/p99 and errors only on GitHub runners.
 * Product SLO: p50 < 5ms on dedicated hardware; enforce locally with ENFORCE_P50=true.
 * Use EVAL_VUS=200 for CI (shared runners); default 2000 for local runs.
 */
import http from 'k6/http';
import { check } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const errorRate = new Rate('errors');
const evalDuration = new Trend('eval_duration');

const VUS = parseInt(__ENV.EVAL_VUS || '2000', 10);
const DURATION = __ENV.EVAL_DURATION || '30s';
const FLAG_KEYS = ['test_flag_1', 'test_flag_2', 'test_flag_3', 'test_flag_4', 'test_flag_5'];

export const options = {
  scenarios: {
    evaluation_constant: {
      executor: 'constant-vus',
      vus: VUS,
      duration: DURATION,
      exec: 'evaluateFlag',
    },
  },
  thresholds: {
    http_req_duration: durationThresholds,
    http_req_failed: ['rate<0.01'],
    errors: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8000';

const durationThresholds = ['p(95)<50', 'p(99)<100'];
if ((__ENV.ENFORCE_P50 || '').toLowerCase() === 'true') {
  durationThresholds.unshift('p(50)<5');
}

function makeEvalBody(i) {
  return JSON.stringify({
    flagKey: FLAG_KEYS[i % FLAG_KEYS.length],
    entityID: `user_${i}`,
    entityType: 'user',
    entityContext: { country: 'US' },
    enableDebug: false,
  });
}

export function evaluateFlag() {
  const i = __VU * 1000000 + __ITER;
  const body = makeEvalBody(i);

  const response = http.post(
    `${BASE_URL}/api/v1/evaluation`,
    body,
    {
      headers: { 'Content-Type': 'application/json' },
      tags: { name: 'Evaluation' },
    }
  );

  evalDuration.add(response.timings.duration);

  const success = check(response, {
    'status is 200': (r) => r.status === 200,
    'assigned a variant': (r) => {
      try {
        const b = JSON.parse(r.body);
        return b.flagKey && b.variantID !== null && b.variantID !== undefined;
      } catch {
        return false;
      }
    },
  });

  errorRate.add(!success);
}

function findFlagId(key) {
  const listed = http.get(`${BASE_URL}/api/v1/flags?key=${encodeURIComponent(key)}`);
  if (listed.status !== 200) {
    return null;
  }
  try {
    const flags = JSON.parse(listed.body);
    return Array.isArray(flags) && flags.length > 0 ? flags[0].id : null;
  } catch {
    return null;
  }
}

function ensureEvalFlag(key, description) {
  const created = http.post(
    `${BASE_URL}/api/v1/flags`,
    JSON.stringify({
      key: key,
      description: description,
      template: 'simple_boolean_flag',
    }),
    { headers: { 'Content-Type': 'application/json' } }
  );

  let id = null;
  if (created.status === 200 || created.status === 201) {
    try {
      id = JSON.parse(created.body).id;
    } catch {
      id = null;
    }
  } else {
    id = findFlagId(key);
  }

  if (id == null) {
    console.log(`Could not create or find flag ${key}: ${created.status}`);
    return;
  }

  const enabled = http.put(
    `${BASE_URL}/api/v1/flags/${id}/enabled`,
    JSON.stringify({ enabled: true }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  if (enabled.status !== 200) {
    console.log(`Could not enable flag ${key}: ${enabled.status}`);
  }
}

export function setup() {
  console.log('Ensuring enabled boolean flags for evaluation load test...');
  for (let i = 0; i < FLAG_KEYS.length; i++) {
    ensureEvalFlag(FLAG_KEYS[i], `Load test evaluation flag ${i + 1}`);
  }
  console.log('Setup complete');
}

export function teardown() {
  console.log('Evaluation load test completed');
}
