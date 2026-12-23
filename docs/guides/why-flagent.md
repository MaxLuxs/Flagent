# Why Flagent?

A short guide to Flagent's value proposition and how it compares to other feature-flag and experimentation platforms.

## Why Flagent?

- **Kotlin and Ktor** — The API and admin UI are written in Kotlin. SDKs exist for Kotlin, Java, JavaScript, Swift, Python, Go, and Dart.
- **Self-hosted** — Your data stays on your infrastructure. Deploy on-premise or in your own cloud.
- **OpenFeature** — The Java provider implements the OpenFeature SDK. On the JVM, `FlagentOfficialProvider` implements the official OpenFeature Kotlin SDK. Other Kotlin Multiplatform targets use the Flagent client in the same module.
- **One platform** — Feature flags, A/B experiments, analytics events, evaluation counts, and crash ingestion in a single UI and API.
- **Self-hosted product features** — Smart Rollout, Anomaly Detection, OAuth/OIDC SSO, RBAC, audit log, change requests, Slack alerts, projects, and environments ship in the public build.
- **Unleash import** — `POST /api/v1/import` with `format=unleash` creates flags from an Unleash feature export.

## Comparison

| Dimension | Flagent | LaunchDarkly | Unleash | OpenFeature (backend-agnostic) |
|-----------|---------|--------------|---------|-------------------------------|
| **Language / framework** | Kotlin / Ktor | Polyglot (SDKs for many languages) | Node/Java-centric, polyglot SDKs | Provider-agnostic; many SDKs |
| **Hosting** | Self-hosted | SaaS + on-prem/PD | Self-hosted, Open Source; SaaS (Unleash Cloud) | Depends on provider |
| **Open source** | Yes (Apache 2.0) | No | Yes (Unleash Open Source) | Spec + open SDKs; backends vary |
| **Experiments (A/B)** | Yes | Yes | Yes | Depends on provider |
| **Analytics** | Events, evaluation counts, per-flag insights | Yes | Yes (integrations) | Depends on provider |
| **Crash by flag** | Yes (list + crash rate used by anomaly/rollout) | Via integrations | Via integrations | Depends on provider |
| **SDKs** | Kotlin (KMP), JS, Swift, Python, Go, Java, Ktor plugin | Many (LD SDKs) | Many (Unleash SDKs) | Many (OpenFeature SDKs) |
| **Security / ops** | OAuth/OIDC SSO, RBAC, audit, change requests, Smart Rollout, Anomaly in the public self-hosted build. SAML is not in the public build. | Full enterprise suite | Pro/Enterprise tiers | Depends on provider |
| **Import** | GitOps YAML/JSON and Unleash feature export | Vendor import tools | Own export/import | Depends on provider |

Sources: public documentation and marketing pages of each product (LaunchDarkly, Unleash, OpenFeature). Comparison is for orientation only; verify current offerings before decisions.

## When to choose Flagent

- **Kotlin / Ktor / JVM teams** — You want a feature-flag and experimentation stack that is native to your stack, with first-class Ktor plugin and type-safe Kotlin SDKs.
- **Self-hosted requirement** — Compliance, data residency, or preference for running the system yourself. Flagent gives you a single deployable backend and UI.
- **Flags + experiments + analytics in one place** — You prefer one admin UI, one API, and one set of concepts (flags, segments, variants, evaluation) instead of stitching several tools.
- **SSO, RBAC, audit, automated rollouts** — These ship in the public self-hosted build.

For a quick run-through, see [Getting Started](getting-started.md). For performance characteristics, see [Benchmarks](../performance/benchmarks.md).
