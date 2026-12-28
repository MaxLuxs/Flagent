# Changelog

All notable changes to Flagent will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed
- GitHub load-test and release gates enforce evaluation p95, p99, and error rate only; p50 stays reported (product SLO p50<5ms on dedicated hardware)
- Evaluation runs CPU work on `Dispatchers.Default`, precomputes segment distributions, and skips gzip for small JSON responses
- Compose, Helm, k8s, and install docs pin the published `ghcr.io/maxluxs/flagent:v0.7.0` image
- Runtime image leaves distroless Debian 13. Java 25 now runs on Debian forky packages with a patched libexpat, uid 65532, and no shell
- Evaluation reuses the cached evaluable flag, skips debug-log mapping when debug is off, and batches metrics inserts more aggressively
- Load tests evaluate enabled boolean flags by key and require a variant assignment
- Duplicate flag keys return 409 instead of 500
- Default `flagent` logger level is INFO

## [0.7.0] - 2026-12-23

### Added
- Docs Pages serves getting started, the bank security checklist, and the Keycloak demo in English and Russian
- Full Chinese UI strings for flags, settings, and debug
- `POST /api/v1/import` accepts `format=unleash` and creates flags from an Unleash feature export
- `./scripts/demo-5min.sh` starts Compose, logs in, creates a flag, and evaluates it
- Sidebar Crash, Debug, and Profile icons use local SVG glyphs

### Changed
- `docs.html` and `sdk.html` load Docsify from `docs/vendor` and do not use Google Fonts or jsDelivr
- why-flagent lists change requests and Unleash import, and states that SAML is not in the public build

### Fixed
- Sample evaluation CI starts the backend with `FLAGENT_ALLOW_INSECURE_DEFAULTS=true` and waits up to 8 minutes for health

## [0.6.1] - 2026-12-23

### Added
- Cosign keyless signature of the GHCR image; release notes include `cosign verify`
- Compose profile `grafana` provisions evaluation, metrics, and anomaly dashboards

### Changed
- Grafana dashboards use the provisioned Postgres datasource and plain SQL buckets
- Distroless accepted-risk review date is 2027-03-23; the High CVE set is unchanged

## [0.6.0] - 2026-12-23

### Added
- Postgres backup and restore scripts, plus backup, HA, admin-network, and air-gap guides
- `/api/v1/live` and `/api/v1/ready`; `/api/v1/health` checks the database
- Optional admin IP allowlist, evaluation rate limit, and previous ingest/admin API keys for rotation
- Release workflow attaches an SPDX SBOM and waits on the evaluation load-test gate
- Dependabot updates and a Gradle wrapper checksum
- Helm `values-prod.yaml` sets Postgres `sslmode=require`

### Changed
- Helm and k8s run as uid 65532
- SQL debug logging, newsletter signup, and pprof stay off unless explicitly enabled
- MCP, Prometheus, and pprof require management auth when JWT is on
- Security scan fails on Critical image findings

## [0.5.1] - 2026-12-23

### Changed
- README, getting started, and the SDK pages describe the JVM OpenFeature provider and the `@FeatureFlag` class selector
- Getting started evaluates flags with `Flagent.builder()` and the official OpenFeature Kotlin API
- Swift feature-flag macros are documented as a design note; no macro ships in this release

## [0.5.0] - 2026-12-23

### Added
- `@FeatureFlag` and a KSP processor that generates a selector for the enabled and disabled implementations
- JVM `FlagentOfficialProvider` implements the official OpenFeature Kotlin SDK
- Swift sample installs `FlagentCrashReporter` and reports a crash with active flag keys
- Crash reporters send `activeFlagKeys` and the ingest key headers
- Android and Swift CI jobs fail when sample evaluation is not HTTP 200

### Changed
- Offline bootstrap keeps the last stored snapshot when the network fetch fails, including an expired snapshot
- Swift offline bootstrap reads the current export JSON shape, so a cached snapshot still evaluates flags
- Kotlin SDK README states that published JVM artifacts require JDK 25

## [0.4.1] - 2026-12-23

### Added
- Pending change requests notify Slack and webhooks subscribed to `change_request.pending`
- The server starts `AiRolloutScheduler` for anomaly detection, smart rollout, and 30-day cleanup

### Changed
- Compose, Helm, k8s, and install docs pin the published `ghcr.io/maxluxs/flagent:v0.4.0` image
- Pending and approved change requests expire after `FLAGENT_CHANGE_REQUEST_TTL_HOURS` (default 168) and cannot be approved or applied

## [0.4.0] - 2026-12-22

### Added
- Compose overlay `docker-compose.keycloak.yml` starts Keycloak next to Flagent for a local OIDC login
- Change requests page lists the queue and lets an operator create, approve, reject, and apply a flag change
- Environments page lists and creates environments; the navbar switcher filters flags by the selected environment
- `GET /api/v1/me` returns the signed-in role and permissions; viewers do not see change-request write actions
- Change requests list pages through the queue, 50 rows at a time
- Authors cannot approve their own change request (`409`); the Approve button is hidden for that row
- Direct enable/disable of a flag in the `prod` environment returns `409`; apply an approved change request instead
- Editors cannot create or mutate flags in the `prod` environment; owners and admins still can
- Environment freeze blocks flag writes until unfrozen; freeze and unfreeze require a reason written to the audit log
- `POST /api/v1/flags/{id}/kill` disables a flag with a required reason, including during freeze and without a prod change request
- Bank security checklist records present, partial, and missing controls without claiming a CIS pass
- Settings → Audit lists management events and filters by actor, action, resource, and time
- `GET /api/v1/audit-logs/export` downloads the same filter as JSON or CSV
- Audit log list pages through results, 50 rows at a time

### Changed
- Empty Crash page tells the operator to connect `FlagentCrashReporter.install()` in the SDK

### Security
- Outgoing webhooks reject loopback, private, link-local, and metadata URLs unless the host is in `FLAGENT_WEBHOOK_ALLOWED_HOSTS`
- Android sample crash reporter sends `FLAGENT_INGEST_KEY` when the sample is built with that env var
- `FLAGENT_EVAL_DEBUG_ENABLED=false` drops evaluation constraint logs even if the client sends `enableDebug=true`. Docker, Compose, Helm, and k8s default this to false
- `/docs` and `/openapi` require management auth when JWT is enabled
- Document accepted risk for distroless OS CVEs that still have no Debian trixie Fixed Version
- SSE `/realtime/sse` and `/api/v1/realtime/sse` require management auth when JWT is enabled. JWT also accepts the `access_token` cookie so the console EventSource can connect
- `POST /auth/login` returns 429 after repeated failures for the same email

## [0.2.1] - 2026-12-22


### Security
- Product management routes (audit, change requests, environments, projects, crash list, anomaly, SSO write) require management auth when JWT is enabled
- Admin login JWT and SSO JWT share `FLAGENT_JWT_AUTH_SECRET` unless `FLAGENT_SSO_JWT_SECRET` is set; a missing role is no longer full access
- Public `GET /sso/providers` returns only id, name, type, and enabled
- Helm and k8s enable JWT, pin `v0.2.1`, and require secrets instead of `changeme` / `latest`
- Client ingest requires `FLAGENT_INGEST_KEY` or management auth when JWT is on
- `GET /api/v1/export/eval_cache/json` is readable without an admin cookie so offline SDKs can bootstrap

### Changed
- Compose pins `ghcr.io/maxluxs/flagent:v0.2.1`
- Crash, Projects, and Alerts are on unless the matching `ENV_FEATURE_*` is false
- Compose `FeatureFlag` shows fallback when the flag is missing or disabled
- Getting-started snippets use `Flagent.builder()`

## [0.2.0] - 2026-12-21

### Added
- `FLAGENT_ALLOW_INSECURE_DEFAULTS` local-only hatch for empty/`admin` password and placeholder JWT secrets
- Root `Package.swift` and `FlagentClient.podspec` so SPM and CocoaPods resolve from the GitHub repo
- Android and iOS SDK compile gates in CI; Swift tests run from the repo root

### Changed
- Console content uses the full available width; controls use pill/card radii from design tokens
- Sidebar order is Dashboard, Flags, Segments, Debug Console, Settings, then Experiments and Analytics
- Crash, Projects, and Alerts are on unless the matching `ENV_FEATURE_*` is false; disabled sections still show an empty state on direct URLs
- SPA routes such as `/flags` and `/dashboard` serve `index.html` instead of a JSON 404
- Docker image enables JWT and no longer ships default admin password or JWT secret; missing or placeholder secrets fail startup
- Cookie auth protects management CRUD when enabled
- Basic auth default whitelist no longer includes `/api/v1/flags`
- Webhook API responses omit `secret` and expose `secretSet`; blank PUT secret keeps the stored value
- GitHub webhooks reject unsigned requests; `FLAGENT_GITHUB_AUTO_CREATE_FLAG` defaults to false
- UI fonts, SortableJS, and Chart.js are served locally instead of public CDNs
- Kotlin and Swift SDK docs and samples point at `kotlin-enhanced` / `swift-enhanced`

## [0.1.7] - 2026-03-05

### Added
- Backend analytics funnels service and migration for analytics events flag/variant linkage
- Crash and analytics repositories and services wired into routes and application startup
- Frontend analytics dashboard and crash dashboard pages with charts and metrics
- Golden-path script and CLI improvements for end-to-end demo flows

### Changed
- Evaluation routes and services: stricter JSON models, evaluation response mapping and tests
- Error handling middleware: JSON 4xx handling for API paths and more robust application tests
- Marketing/landing pages, blog, and docs updated to reflect analytics and dashboards

### Fixed
- Evaluation tests and application module tests to reflect new error handling and evaluation shape
- Recorder tests (Kafka, Kinesis, PubSub) and evaluation event repository tests for new metrics paths

## [0.1.6] - 2025-02-08

## [0.1.5] - 2025-02-08

### Added
- Pre-commit hook and `check-version-sync.sh` to enforce VERSION consistency across the project
- `scripts/install-hooks.sh` for one-time hook setup after clone
- Extended `sync-version.sh` to update docs, SDK READMEs, and frontend ShellLayout

### Changed
- Unified Maven artifact names (kotlin-client, kotlin-enhanced, kotlin-debug-ui) in docs and build configs
- Documentation restructure: internal plans moved to internal/docs/, deployment JAR paths corrected

## [0.1.4] - 2025-02-08

### Added
- Core metrics: `evaluation_events` table, `CoreMetricsService`, `EvaluationEventRepository`, `GET /api/v1/metrics/overview` (OSS only when enterprise absent)
- Enterprise contract: `EnterpriseConfigurator.configureRoutes(Routing, EnterpriseBackendContext)` for registering tenant/billing/SSO routes from enterprise module
- `EnterpriseBackendContext`: `createTenantSchema`, `runTenantSchemaMigrations`, `dropTenantSchema` for tenant provisioning in enterprise
- Backend `Database`: tenant schema helpers for enterprise (`createTenantSchema`, `runTenantSchemaMigrations`, `dropTenantSchema`)
- When enterprise absent: core creates tenant/billing/SSO tables (self-hosted) and registers routes via `DefaultEnterpriseConfigurator.configureRoutes`
- When enterprise present: `EnterprisePlugin.configure()` runs migrations; route registration in enterprise is prepared (repos/services/routes move is follow-up)

### Fixed
- Fixed all broken links in README files
- Generated SDK documentation (JavaScript, Swift, Kotlin)
- Fixed SDK generation scripts to use correct project root path
- Updated .gitignore to include SDK documentation

### Changed
- SDK documentation is now included in repository for better discoverability
- Application.kt: tenant/billing/SSO middleware and routes only when enterprise absent; always calls `enterpriseConfigurator.configureRoutes()`; enterprise tables created by enterprise when present, by core when absent

## [0.1.0] - 2025-01-18

### Added
- Initial release of Flagent
- Feature flags management
- A/B testing and experimentation
- Dynamic configuration
- REST API for flags management and evaluation
- Kotlin/Ktor backend
- Compose for Web frontend
- Multiple database support (PostgreSQL, MySQL, SQLite)
- Authentication middleware (JWT, Basic, Header, Cookie)
- Data recording (Kafka, Kinesis, PubSub)
- OpenAPI/Swagger documentation
- Kotlin and JavaScript SDKs
- Professional CI/CD infrastructure with GitHub Actions
- Docker multi-stage build support
- Comprehensive documentation with Docsify (English and Russian)
- GitHub templates for Issues and Pull Requests
- Security scanning with CodeQL
- Code coverage tracking with Codecov
- Makefile for build automation
- LICENSE (Apache 2.0)

### Changed
- Improved README.md with professional badges and structure
- Enhanced documentation structure

### Security
- Added CodeQL security scanning workflow

[Unreleased]: https://github.com/MaxLuxs/Flagent/compare/v0.7.0...HEAD
[0.7.0]: https://github.com/MaxLuxs/Flagent/compare/v0.6.1...v0.7.0
[0.6.1]: https://github.com/MaxLuxs/Flagent/compare/v0.6.0...v0.6.1
[0.6.0]: https://github.com/MaxLuxs/Flagent/compare/v0.5.1...v0.6.0
[0.5.1]: https://github.com/MaxLuxs/Flagent/compare/v0.5.0...v0.5.1
[0.5.0]: https://github.com/MaxLuxs/Flagent/compare/v0.4.1...v0.5.0
[0.4.1]: https://github.com/MaxLuxs/Flagent/compare/v0.4.0...v0.4.1
[0.4.0]: https://github.com/MaxLuxs/Flagent/compare/v0.2.1...v0.4.0
[0.2.1]: https://github.com/MaxLuxs/Flagent/compare/v0.2.0...v0.2.1
[0.2.0]: https://github.com/MaxLuxs/Flagent/compare/v0.1.7...v0.2.0
[0.1.7]: https://github.com/MaxLuxs/Flagent/compare/v0.1.6...v0.1.7
[0.1.6]: https://github.com/MaxLuxs/Flagent/compare/v0.1.5...v0.1.6
[0.1.5]: https://github.com/MaxLuxs/Flagent/compare/v0.1.4...v0.1.5
[0.1.4]: https://github.com/MaxLuxs/Flagent/compare/v0.1.0...v0.1.4
[0.1.0]: https://github.com/MaxLuxs/Flagent/releases/tag/v0.1.0
