<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a>
</p>

# Flagent

Self-hosted feature flags, rollouts, and A/B tests. Kotlin/Ktor API and web UI in one process. Apache 2.0.

![Flagent UI walkthrough](docs/assets/flagent-quickstart.gif)

![Flags list](docs/assets/screenshots/screenshot-flags-list.png)

<p align="center">
  <img src="docs/assets/screenshots/screenshot-dashboard.png" alt="Dashboard" width="49%">
  <img src="docs/assets/screenshots/screenshot-create-flag.png" alt="Create a flag" width="49%">
</p>
<p align="center">
  <img src="docs/assets/screenshots/screenshot-experiments.png" alt="Experiments" width="49%">
  <img src="docs/assets/screenshots/screenshot-debug-console.png" alt="Debug console" width="49%">
</p>

## Quick Start

```bash
docker run -d --name flagent -p 18000:18000 \
  -v flagent-data:/data \
  -e FLAGENT_ADMIN_EMAIL="admin@local" \
  -e FLAGENT_ADMIN_PASSWORD="replace-with-a-strong-password" \
  -e FLAGENT_JWT_AUTH_SECRET="replace-with-a-unique-secret-32chars-min" \
  ghcr.io/maxluxs/flagent:v0.4.0
```

Open http://localhost:18000 and sign in with `admin@local` and the password you set. The image rejects an empty password and the password `admin`.

Evaluate a flag:

```bash
curl -s http://localhost:18000/api/v1/evaluation \
  -H "Content-Type: application/json" \
  -d '{"flagKey":"new_checkout","entityID":"user-1"}'
```

Kotlin client after the server is up:

```kotlin
val client = Flagent.builder()
    .baseUrl("http://localhost:18000/api/v1")
    .build()
runBlocking {
    if (client.isEnabled("new_checkout", "user-1")) {
        // new checkout
    }
}
```

JVM artifacts are on [GitHub Packages](https://github.com/MaxLuxs/Flagent/packages) and need a GitHub token with `read:packages`. They are not on Maven Central yet. Use the version from the [latest release](https://github.com/MaxLuxs/Flagent/releases). Details: [Kotlin Enhanced](sdk/kotlin-enhanced/README.md).

## What you get

- Feature flags, kill switches, percentage rollouts, segments, and constraints
- Multi-variant experiments with deterministic bucketing
- Admin UI, debug console, SQLite / PostgreSQL / MySQL
- Self-hosted SSO (OAuth/OIDC), RBAC, audit log, Smart Rollout, anomaly alerts
- SDKs for Kotlin, Java, JavaScript, Swift, Python, Go, Dart

Status: active development. Current published image and release: `v0.4.0`. Source on `main` may be ahead of that tag.

## PostgreSQL

```bash
git clone https://github.com/MaxLuxs/Flagent.git
cd Flagent
export POSTGRES_PASSWORD='replace-with-a-db-password'
export FLAGENT_ADMIN_PASSWORD='replace-with-a-strong-password'
export FLAGENT_JWT_AUTH_SECRET='replace-with-a-unique-secret-32chars-min'
docker compose up -d
```

Compose fails if those variables are unset. See [docker-compose.yml](docker-compose.yml).

Grafana dashboards: set `GRAFANA_ADMIN_PASSWORD` and run `docker compose --profile grafana up -d`. Verify a release image with [docs/guides/image-verify.md](docs/guides/image-verify.md).

## SDKs

| SDK | Docs |
|-----|------|
| Kotlin Enhanced | [sdk/kotlin-enhanced](sdk/kotlin-enhanced/README.md) |
| Ktor plugin | [ktor-flagent](ktor-flagent/README.md) |
| Java / Spring Boot | [sdk/java](sdk/java/README.md) · [sdk/spring-boot-starter](sdk/spring-boot-starter/README.md) |
| JavaScript | [sdk/javascript-enhanced](sdk/javascript-enhanced/README.md) |
| Swift | [sdk/swift-enhanced](sdk/swift-enhanced/README.md) |
| Python | [sdk/python](sdk/python/README.md) |
| Go | [sdk/go-enhanced](sdk/go-enhanced/README.md) |
| Dart / Flutter | [sdk/flutter-enhanced](sdk/flutter-enhanced/README.md) |
| OpenFeature Java provider | [sdk/java-openfeature](sdk/java-openfeature/README.md) |
| Kotlin OpenFeature provider | [sdk/kotlin-openfeature](sdk/kotlin-openfeature/README.md) (JVM uses the official OpenFeature Kotlin SDK) |
| `@FeatureFlag` selector | [docs/guides/feature-flag-selection.md](docs/guides/feature-flag-selection.md) |

JS, Python, and Dart packages are not on npm, PyPI, or pub.dev yet. Build them from this repo or use the release assets.

## Docs

- [Getting Started](docs/guides/getting-started.md)
- [Configuration](docs/guides/configuration.md)
- [Deployment](docs/guides/deployment.md)
- [Benchmarks](docs/performance/benchmarks.md)
- [Site](https://maxluxs.github.io/Flagent/)

Load-test targets and how to reproduce them are in the benchmarks doc. This README does not quote a latency SLA.

## Develop

JDK 25. From the repo root:

```bash
export FLAGENT_ADMIN_EMAIL=admin@local
export FLAGENT_ADMIN_PASSWORD=admin
export FLAGENT_JWT_AUTH_SECRET=dev-secret-at-least-32-characters-long
export FLAGENT_JWT_AUTH_ENABLED=true
export FLAGENT_ALLOW_INSECURE_DEFAULTS=true
./gradlew :backend:run
```

`FLAGENT_ALLOW_INSECURE_DEFAULTS` is for local runs only.

## License

[Apache 2.0](LICENSE)
