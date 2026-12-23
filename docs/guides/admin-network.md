# Admin network baseline

Evaluation stays public. The admin console, flag CRUD, MCP, Prometheus, and pprof do not have to be.

## IP allowlist

```bash
FLAGENT_ADMIN_IP_ALLOWLIST=10.0.0.0/8,192.168.10.4
```

When the list is set, requests from other addresses get 403 on admin routes. These stay public:

- `POST /api/v1/evaluation` and `/evaluation/batch`
- `/api/v1/health`, `/api/v1/live`, `/api/v1/ready`
- client ingest: crashes, metrics, analytics events
- the GitHub webhook

## NetworkPolicy

`k8s/networkpolicy.yaml` is the cluster baseline. Evaluation and the admin API share port 18000, so the policy allows namespaces labeled `flagent-client=true` or `flagent-admin=true`. It cannot expose evaluation to the whole cluster and hide the console on the same port.

Evaluation does not require a client certificate. mTLS belongs on the admin ingress in front of the console, not on `/api/v1/evaluation`.

## Key rotation

`FLAGENT_INGEST_KEY` and `FLAGENT_ADMIN_API_KEY` are read at process start. To rotate without rebuilding the image:

1. Set `FLAGENT_INGEST_KEY_PREVIOUS` or `FLAGENT_ADMIN_API_KEY_PREVIOUS` to the current key.
2. Set the new key in `FLAGENT_INGEST_KEY` or `FLAGENT_ADMIN_API_KEY`.
3. Restart the process. Both keys work.
4. Move clients to the new key, then clear the previous variable and restart again.

## Evaluation rate limit

```bash
FLAGENT_EVAL_RATE_LIMIT_PER_MINUTE=600
```

`0` disables the limit. The counter is per client IP and per process. A limited client gets 429. Load-test runs leave the limit at 0.
