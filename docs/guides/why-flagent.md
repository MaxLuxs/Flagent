# Why Flagent?

A short guide to Flagent's value proposition and how it compares to other feature-flag and experimentation platforms.

## Why Flagent?

- **Kotlin-native** — The first feature-flag platform built with Kotlin and Ktor at the core. Type-safe SDKs, coroutines, and clean architecture. No wrappers or second-class support: your backend and mobile stack speak the same language as the platform.
- **Self-hosted** — Your data stays on your infrastructure. Deploy on-premise or in your own cloud.
- **OpenFeature-friendly** — Evaluation follows industry-standard semantics. You can migrate from or integrate with OpenFeature providers and keep a consistent mental model for flags and experiments.
- **One platform** — Feature flags, A/B experiments, analytics events, evaluation counts, and crash ingestion in a single UI and API. No juggling multiple tools for rollout, experimentation, and observability.

## Comparison

| Dimension | Flagent | LaunchDarkly | Unleash | OpenFeature (backend-agnostic) |
|-----------|---------|--------------|---------|-------------------------------|
| **Language / framework** | Kotlin-native (Ktor, coroutines) | Polyglot (SDKs for many languages) | Node/Java-centric, polyglot SDKs | Provider-agnostic; many SDKs |
| **Hosting** | Self-hosted | SaaS + on-prem/PD | Self-hosted, Open Source; SaaS (Unleash Cloud) | Depends on provider |
| **Open source** | Yes (Apache 2.0) | No | Yes (Unleash Open Source) | Spec + open SDKs; backends vary |
| **Experiments (A/B)** | Yes | Yes | Yes | Depends on provider |
| **Analytics** | Events, evaluation counts | Yes | Yes (integrations) | Depends on provider |
| **Crash by flag** | Yes (list in the UI) | Via integrations | Via integrations | Depends on provider |
| **SDKs** | Kotlin (KMP), JS, Swift, Python, Go, Java, Ktor plugin | Many (LD SDKs) | Many (Unleash SDKs) | Many (OpenFeature SDKs) |

Sources: public documentation and marketing pages of each product (LaunchDarkly, Unleash, OpenFeature). Comparison is for orientation only; verify current offerings before decisions.

## When to choose Flagent

- **Kotlin / Ktor / JVM teams** — You want a feature-flag and experimentation stack that is native to your stack, with first-class Ktor plugin and type-safe Kotlin SDKs.
- **Self-hosted requirement** — Compliance, data residency, or preference for running the system yourself. Flagent gives you a single deployable backend and UI.
- **Flags + experiments + analytics in one place** — You prefer one admin UI, one API, and one set of concepts (flags, segments, variants, evaluation) instead of stitching several tools.

For a quick run-through, see [Getting Started](getting-started.md). For performance characteristics, see [Benchmarks](../performance/benchmarks.md).
