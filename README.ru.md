<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a>
</p>

# Flagent

Self-hosted feature flags, rollout и A/B-тесты. API на Kotlin/Ktor и веб-UI в одном процессе. Apache 2.0.

![Обзор UI Flagent](docs/assets/flagent-quickstart.gif)

![Список флагов](docs/assets/screenshots/screenshot-flags-list.png)

<p align="center">
  <img src="docs/assets/screenshots/screenshot-dashboard.png" alt="Дашборд" width="49%">
  <img src="docs/assets/screenshots/screenshot-create-flag.png" alt="Создание флага" width="49%">
</p>
<p align="center">
  <img src="docs/assets/screenshots/screenshot-experiments.png" alt="Эксперименты" width="49%">
  <img src="docs/assets/screenshots/screenshot-debug-console.png" alt="Debug console" width="49%">
</p>

## Быстрый старт

```bash
docker run -d --name flagent -p 18000:18000 \
  -v flagent-data:/data \
  -e FLAGENT_ADMIN_EMAIL="admin@local" \
  -e FLAGENT_ADMIN_PASSWORD="replace-with-a-strong-password" \
  -e FLAGENT_JWT_AUTH_SECRET="replace-with-a-unique-secret-32chars-min" \
  ghcr.io/maxluxs/flagent:v0.4.0
```

Откройте http://localhost:18000 и войдите как `admin@local` с паролем, который задали. Образ не принимает пустой пароль и пароль `admin`.

Проверка флага:

```bash
curl -s http://localhost:18000/api/v1/evaluation \
  -H "Content-Type: application/json" \
  -d '{"flagKey":"new_checkout","entityID":"user-1"}'
```

Kotlin-клиент, когда сервер уже запущен:

```kotlin
val client = Flagent.builder()
    .baseUrl("http://localhost:18000/api/v1")
    .build()
runBlocking {
    if (client.isEnabled("new_checkout", "user-1")) {
        // новый checkout
    }
}
```

JVM-артефакты лежат в [GitHub Packages](https://github.com/MaxLuxs/Flagent/packages). Для чтения нужен GitHub token с `read:packages`. В Maven Central их пока нет. Версию берите из [последнего релиза](https://github.com/MaxLuxs/Flagent/releases). Подробности: [Kotlin Enhanced](sdk/kotlin-enhanced/README.md).

## Что внутри

- Feature flags, kill switch, процентный rollout, сегменты и constraints
- Мультивариантные эксперименты с детерминированным bucketing
- Admin UI, debug console, SQLite / PostgreSQL / MySQL
- Self-hosted SSO (OAuth/OIDC), RBAC, audit log, Smart Rollout, anomaly alerts
- SDK: Kotlin, Java, JavaScript, Swift, Python, Go, Dart

Статус: active development. Опубликованный образ и релиз: `v0.4.0`. `main` может быть впереди этого тега.

## PostgreSQL

```bash
git clone https://github.com/MaxLuxs/Flagent.git
cd Flagent
export POSTGRES_PASSWORD='replace-with-a-db-password'
export FLAGENT_ADMIN_PASSWORD='replace-with-a-strong-password'
export FLAGENT_JWT_AUTH_SECRET='replace-with-a-unique-secret-32chars-min'
docker compose up -d
```

Без этих переменных Compose не стартует. См. [docker-compose.yml](docker-compose.yml).

## SDK

| SDK | Документация |
|-----|----------------|
| Kotlin Enhanced | [sdk/kotlin-enhanced](sdk/kotlin-enhanced/README.md) |
| Ktor plugin | [ktor-flagent](ktor-flagent/README.md) |
| Java / Spring Boot | [sdk/java](sdk/java/README.md) · [sdk/spring-boot-starter](sdk/spring-boot-starter/README.md) |
| JavaScript | [sdk/javascript-enhanced](sdk/javascript-enhanced/README.md) |
| Swift | [sdk/swift-enhanced](sdk/swift-enhanced/README.md) |
| Python | [sdk/python](sdk/python/README.md) |
| Go | [sdk/go-enhanced](sdk/go-enhanced/README.md) |
| Dart / Flutter | [sdk/flutter-enhanced](sdk/flutter-enhanced/README.md) |
| OpenFeature Java provider | [sdk/java-openfeature](sdk/java-openfeature/README.md) |
| Kotlin OpenFeature provider | [sdk/kotlin-openfeature](sdk/kotlin-openfeature/README.md) (на JVM — официальный OpenFeature Kotlin SDK) |
| Выбор реализации через `@FeatureFlag` | [docs/guides/feature-flag-selection.md](docs/guides/feature-flag-selection.md) |

Пакеты JS, Python и Dart пока не опубликованы в npm, PyPI и pub.dev. Собирайте из этого репозитория или берите assets релиза.

## Документация

- [Начало работы](docs/languages/ru/guides/getting-started.ru.md)
- [Конфигурация](docs/languages/ru/guides/configuration.ru.md)
- [Развёртывание](docs/languages/ru/guides/deployment.ru.md)
- [Бенчмарки](docs/languages/ru/performance/benchmarks.ru.md)
- [Сайт](https://maxluxs.github.io/Flagent/)

Цели нагрузочных тестов и способ их повторить — в бенчмарках. Этот README не обещает SLA по задержке.

## Разработка

Нужен JDK 25. Из корня репозитория:

```bash
export FLAGENT_ADMIN_EMAIL=admin@local
export FLAGENT_ADMIN_PASSWORD=admin
export FLAGENT_JWT_AUTH_SECRET=dev-secret-at-least-32-characters-long
export FLAGENT_JWT_AUTH_ENABLED=true
export FLAGENT_ALLOW_INSECURE_DEFAULTS=true
./gradlew :backend:run
```

`FLAGENT_ALLOW_INSECURE_DEFAULTS` только для локального запуска.

## Лицензия

[Apache 2.0](LICENSE)
