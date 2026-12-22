# Bank security checklist

This is a fact sheet for a closed-contour review. It is not a CIS certification and not a 1.0 attestation.

Scope: this tree (0.3 change-request UI and 0.4 governance on top of 0.2.1 API). `main` can lag open PRs. Where a control lives on another open PR, the table says so.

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
| Login rate limit / lockout | Missing | `POST /auth/login` has no attempt throttle in this tree. |
| Client ingest key | Partial | With JWT on, crash/metrics/analytics POST need management auth or `FLAGENT_INGEST_KEY`. Android sample still constructs the crash reporter with `apiKey = null`. |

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
| Environments UI | Missing | API exists. Environments screens are on a separate open PR, not this branch. |
| Audit log UI and JSON/CSV export | Missing | `GET /api/v1/audit-logs` exists. Settings Audit UI and `/audit-logs/export` are on a separate open PR. |

## Delivery

| Control | Status | Fact |
| --- | --- | --- |
| Compose / Helm / k8s image pin | Present | Compose, Helm, and k8s default to `ghcr.io/maxluxs/flagent:v0.4.0`. |
| Helm JWT and required secrets | Present | Chart enables JWT. Password and JWT secret have empty defaults, not `changeme`. |
| Helm / k8s runAsUser | Partial | Chart `runAsUser`/`fsGroup` are 1000. Distroless image user is 65532. |
| Postgres TLS | Missing | Helm and k8s JDBC URLs use `sslmode=disable`. |
| Distroless nonroot | Present | Runtime image is `gcr.io/distroless/java25-debian13:nonroot`. |
| Distroless OS CVEs | Partial | `SECURITY.md` on `main` records accepted High findings with review date 2026-03-22. This branch's `SECURITY.md` does not yet carry that table. Alerts are not dismissed. |
| SBOM / image signature | Missing | Release workflow does not attach an SBOM or Cosign signature. |
| Backup script | Partial | `infrastructure/scripts/backup-database.sh` dumps Postgres. There is no restore runbook in this tree. |
| HA runbook | Missing | Helm `replicaCount: 3` is not an HA guide. Eval cache refresh is 60s. |
| Load-test gate on release tag | Missing | k6 runs on PRs to `main`. Tag publish does not wait on that job. |

## Observability of the control plane

| Control | Status | Fact |
| --- | --- | --- |
| Evaluation remains public | Present | `/evaluation` stays on the JWT whitelist. That is intentional. |
| Eval debug flag | Partial | `FLAGENT_EVAL_DEBUG_ENABLED` defaults to `true`. Docker/prod do not force it off. |
| SSE requires auth | Missing | `GET /api/v1/realtime/sse` is not behind management auth. |
| `/docs` and `/openapi` | Missing | Swagger UI and the OpenAPI document stay reachable with JWT on. |
| Webhook SSRF deny list | Missing | Webhook delivery does not reject loopback, link-local, or metadata URLs. |
| GitHub webhook HMAC | Present | Unsigned GitHub deliveries return 401 when the secret is set. |

## Local IdP demo

| Control | Status | Fact |
| --- | --- | --- |
| Keycloak compose overlay | Missing | Not in this branch. The overlay and `docs/guides/keycloak-demo.md` are a separate open PR against `main`. |

## What this checklist does not claim

- CIS Benchmark pass, SOC 2, or a signed 1.0 attestation.
- That every **Present** row is already on `main`.
- That Trivy High is zero.

Review this page when a listed PR merges, when Debian publishes a Fixed Version for the accepted CVEs, or before a bank install.
