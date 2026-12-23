# High availability

Helm `replicaCount: 3` runs three Flagent processes. It is not sticky. Each process keeps its own eval cache.

## What stays consistent

Flag writes go to Postgres. A write on one replica is visible to the others after `FLAGENT_EVALCACHE_REFRESHINTERVAL` (chart default 60000 ms). Until that refresh, two replicas can evaluate the same flag differently.

## What breaks

- In-memory login lockout is per process. A client can retry on another replica.
- The evaluation rate limit, when enabled, is per process.
- SSE subscribers stay on the replica that accepted the connection.
- `/api/v1/live` only says the process is up. `/api/v1/ready` fails when that replica cannot reach Postgres.

## Baseline

Put Postgres behind TLS (`sslmode=require`). Point readiness at `/api/v1/ready` and liveness at `/api/v1/live`. Keep at least two replicas and a disruption budget. Do not treat the eval cache as a second source of truth.
