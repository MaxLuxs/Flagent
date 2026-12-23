# Bank security checklist

This is a fact sheet for a closed-contour review. It is not a CIS certification and not a 1.0 attestation.

Scope: this tree. The table records what the code does now.

Status values:

- **Present** — the control is in this tree and matches the cited file.
- **Partial** — something exists, with a named gap.
- **Missing** — not in this tree.
- **Accepted** — known residual risk with owner and review date.

## Identity and access

| Control | Status | Fact |
| --- | --- | --- |
| Docker JWT on, no baked admin password | Present | Image sets `FLAGENT_JWT_AUTH_ENABLED=true`. Startup fails without a real admin password and JWT secret unless `FLAGENT_ALLOW_INSECURE_DEFAULTS=true`. See `SECURITY.md`. |
| Process/jar JWT default | Partial | `FLAGENT_JWT_AUTH_ENABLED` defaults to `false` so a local jar and CI can start. A non-Docker prod process must set JWT on. See `docs/guides/configuration.md`. |
| Product routes require management auth | Present | Audit, change requests, environments, projects, crash list, anomaly, SSO write sit behind `withManagementAuth` when JWT is on. |
| Null role is not full access | Present | RBAC denies a missing role when JWT management auth is on. |
| Public SSO login list | Present | `GET /sso/providers` returns the public DTO (`toPublicDTO()`), not client secret. |
| SSO provider write | Present | `POST /sso/providers` and `/tenants/me/sso/providers` require management auth. |
| SAML | Missing | Public build returns 501. Use OAuth or OIDC. |
| Login rate limit / lockout | Present | `POST /auth/login` locks an email after `FLAGENT_LOGIN_MAX_FAILURES` failures. |
| Client ingest key | Present | With JWT on, crash/metrics/analytics POST need management auth or `FLAGENT_INGEST_KEY`. The Android sample sends `FLAGENT_INGEST_KEY` from the build environment. |

## Change control

| Control | Status | Fact |
| --- | --- | --- |
| Change requests API | Present | Create, approve, reject, apply. |
| Change requests UI | Present | Queue, diff, approve, reject, apply. |
| Viewer cannot approve | Present | Viewer write actions are hidden; API still enforces RBAC. |
| Self-approve blocked | Present | Author approve returns 409. |
| Prod enable/disable via approved CR | Present | Direct toggle in environment key `prod` returns 409 and writes `flag.enable_blocked`. Apply of an approved CR still works. |
| Editor cannot write prod flags | Present | MEMBER/EDITOR prod mutations return 403. OWNER/ADMIN can write; enable still needs a CR. |
| Freeze window | Present | `PUT /api/v1/environments/{id}/freeze` requires a reason. Flag writes return 409 while frozen. Reason is in the audit log. |
| Kill switch with reason | Present | `POST /api/v1/flags/{id}/kill` requires a reason, writes `flag.killed`, works during freeze, and still denies editor prod writes. |
| Pending CR expiry | Present | Pending and approved change requests older than `FLAGENT_CHANGE_REQUEST_TTL_HOURS` (default 168) cannot be approved or applied. |
| Environments UI | Present | `EnvironmentsPage` lists and creates environments. |
| Audit log UI and JSON/CSV export | Present | Settings Audit UI and `GET /api/v1/audit-logs/export`. |

## Delivery

| Control | Status | Fact |
| --- | --- | --- |
| Compose / Helm / k8s image pin | Present | Compose, Helm, and k8s default to `ghcr.io/maxluxs/flagent:v0.7.0`. |
| Helm JWT and required secrets | Present | Chart enables JWT. Password and JWT secret have empty defaults, not `changeme`. |
| Helm / k8s runAsUser | Present | Chart and `k8s/deployment.yaml` set `runAsUser`/`fsGroup` to 65532. |
| Postgres TLS | Partial | `k8s/deployment.yaml` and `helm/flagent/values-prod.yaml` use `sslmode=require`. The chart default stays `disable` because the bundled Postgres subchart has no TLS. |
| Nonroot runtime, no shell | Present | Runtime is Temurin 25 on Debian forky packages, uid 65532, no shell. |
| Runtime OS CVEs | Present | Distroless Debian 13 accepted-risk table is gone. `SECURITY.md` records the forky runtime and the libexpat patch. Alerts are not dismissed. |
| SBOM / image signature | Present | `release.yml` attaches `flagent-sbom.spdx.json`. `cd_docker.yml` signs the pushed digest with Cosign. Verify with `docs/guides/image-verify.md`. |
| Backup script | Present | `backup-database.sh` and `restore-database.sh`, with `docs/guides/backup-restore.md`. |
| HA runbook | Present | `docs/guides/ha.md` describes the 60s eval cache and per-process limits. |
| Load-test gate on release tag | Present | `release.yml` runs the evaluation k6 gate before publishing. The threshold stays p95 50 ms. |

## Observability of the control plane

| Control | Status | Fact |
| --- | --- | --- |
| Evaluation remains public | Present | `/evaluation` stays on the JWT whitelist. That is intentional. |
| Eval debug flag | Present | The jar default is `true`. The Docker image, Compose, Helm, and k8s set `FLAGENT_EVAL_DEBUG_ENABLED=false`. |
| SSE requires auth | Present | `GET /api/v1/realtime/sse` sits behind `withManagementAuth` when JWT is on. |
| `/docs` and `/openapi` | Present | With JWT on, `/docs` and `/openapi` require a management credential. |
| Webhook SSRF deny list | Present | `WebhookUrlGuard` rejects loopback, private, link-local, and metadata URLs unless the host is allowlisted. |
| GitHub webhook HMAC | Present | Unsigned GitHub deliveries return 401 when the secret is set. |
| Grafana dashboards | Present | `docker compose --profile grafana up -d` provisions evaluation, metrics, and anomaly dashboards from `infrastructure/grafana/dashboards`. |

## Local IdP demo

| Control | Status | Fact |
| --- | --- | --- |
| Keycloak compose overlay | Present | `docker-compose.keycloak.yml` and `docs/guides/keycloak-demo.md`. |

## What this checklist does not claim

- CIS Benchmark pass, SOC 2, or a signed 1.0 attestation.
- That Trivy High is zero.
- That Kotlin CodeQL is on. The current CodeQL CLI rejects Kotlin 2.5, so the workflow analyzes Java only.
- That a dependency license allowlist is enforced.

Review this page when a listed PR merges, when Debian publishes a Fixed Version for the accepted CVEs, or before a bank install.
