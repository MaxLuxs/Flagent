# Internal / private module

This directory can hold the **flagent-enterprise** module for SaaS pieces: multi-tenancy, tenant admin, Stripe billing, plans, usage metering, public cloud signup, and license issuance.

Self-hosted product features (Smart Rollout, anomaly detection, client metrics, OAuth/OIDC SSO, RBAC, audit log, Slack alerts, projects, environments, change requests) live in the public backend under `flagent.product` and register when the private JAR is absent.

Internal documentation (build plans, migration plans) is in `internal/docs/`.

## Open-source build (no enterprise)

- If `internal/flagent-enterprise` is absent or empty, the build uses core plus the in-tree product routes. No submodule init needed.
- Clone: `git clone https://github.com/MaxLuxs/Flagent.git`

## Private module build

- If `internal/flagent-enterprise/build.gradle.kts` exists, the project includes `:flagent-enterprise` and the backend depends on it.
- When the enterprise JAR is on the classpath (ServiceLoader), it registers tenant, billing, and signup routes. In-tree product routes are skipped to avoid duplicate paths.
- To use the **private repo** as submodule:  
  `git submodule add git@github.com:MaxLuxs/Flagent-Enterprise.git internal/flagent-enterprise`  
  (or `https://github.com/MaxLuxs/Flagent-Enterprise.git` over HTTPS)  
  Then clone with: `git clone --recursive <url>` or run `git submodule update --init --recursive`.
