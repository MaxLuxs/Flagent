# Часто задаваемые вопросы (FAQ)

Ответы на типичные вопросы о Flagent.

## Общие вопросы

### Что такое Flagent?

Flagent — open-source платформа для feature flags и экспериментов на Kotlin/Ktor. Позволяет безопасно выкатывать фичи, проводить A/B тесты и управлять динамической конфигурацией с тонкой сегментацией и аналитикой в реальном времени.

### Flagent бесплатный?

Да. Flagent распространяется под Apache 2.0, в том числе для коммерческого использования.

### Чем Flagent отличается от других решений?

- **Современный стек**: Kotlin/Ktor, Kotlin Coroutines, высокая производительность
- **Нативный Kotlin SDK**: полноценная поддержка Kotlin
- **Self-Hosted**: полный контроль над инфраструктурой и данными
- **Production-Ready**: Clean Architecture, лучшие практики
- **Open Source**: активная разработка

### Чем Flagent отличается от LaunchDarkly (и других)?

Flagent — **Kotlin-native**, **self-hosted** и **open source** (Apache 2.0). В отличие от LaunchDarkly, вы запускаете Flagent у себя и владеете данными. Возможности: feature flags, A/B эксперименты, постепенные раскаты, kill switches, таргетинг, client-side evaluation (Kotlin Enhanced, Go Enhanced), аналитика крашей по флагам, Smart Rollout, Anomaly Detection, OAuth/OIDC SSO и RBAC. В приватном модуле остаются мультитенантность, биллинг и облачный signup.

### Нужен ли свой сервер?

Да — вы запускаете Flagent сами (Docker, Kubernetes или из исходников). Нужен сервер (или кластер) и БД (PostgreSQL, MySQL или SQLite). Нет поминутной оплаты; полный контроль и хранение данных у себя.

### Как быстро начать?

Самый быстрый способ — Docker:

```bash
docker pull ghcr.io/maxluxs/flagent
docker run -d -p 18000:18000 \
  -e FLAGENT_ADMIN_EMAIL=admin@local \
  -e FLAGENT_ADMIN_PASSWORD='replace-with-a-strong-password' \
  -e FLAGENT_JWT_AUTH_SECRET='replace-with-a-unique-secret-32chars-min' \
  ghcr.io/maxluxs/flagent
```

Откройте `http://localhost:18000`. Образ включает JWT и не стартует без этих секретов. Подробнее: [Getting Started](getting-started.md).

### Какие БД поддерживаются?

PostgreSQL (рекомендуется для production), MySQL, SQLite (только для разработки).

### Можно ли запускать в Kubernetes?

Да. Flagent stateless, подходит для Kubernetes. См. [Deployment](deployment.md).

### Системные требования?

Память: минимум 512 MB, рекомендуется 2 GB+. CPU: 1 ядро минимум, 2+ рекомендуется. БД: PostgreSQL 12+, MySQL 8+ или SQLite 3.

### Flagent готов к production?

Да: быстрый evaluation, горизонтальное масштабирование, пул соединений к БД, health check, метрики Prometheus, обработка ошибок и логирование.

## Feature flags

### Как создать флаг?

Через Web UI (`http://localhost:18000`), REST API (`POST /api/v1/flags`) или SDK (Kotlin, JavaScript, Swift).

### Как проверить, включён ли флаг?

Через Kotlin SDK: `Flagent.builder().baseUrl(...).build().isEnabled("my-feature")`. См. примеры в [Getting Started](getting-started.md).

### Как делать постепенный rollout?

Создайте флаг, задайте процент (например 10%), следите за метриками, постепенно увеличивайте (10% → 50% → 100%). Подробнее: [Use Cases](use-cases.md).

### Можно ли мгновенно выключить фичу в production?

Да. Флаги переключаются через UI или API без деплоя (kill switch).

## A/B тестирование

Флаг с несколькими вариантами → задать распределение → evaluation в коде → сбор метрик по вариантам → анализ. Назначение детерминировано (MurmurHash3). Поддерживается A/B/n. Статистическая значимость и экспорт данных — в расширенных возможностях.

## SDK и интеграция

Официальные SDK: Kotlin (JVM, Android, KMP), JavaScript/TypeScript (Node.js, браузер, React), Swift (iOS, macOS, tvOS). Есть Ktor-плагин (`ktor-flagent`) и Spring Boot Starter (`flagent-spring-boot-starter`). См. [README — SDKs](https://github.com/MaxLuxs/Flagent/blob/main/README.md#-sdks).

## Производительность

Низкая задержка за счёт in-memory кэша; типично < 10 ms на запрос. 100+ evaluations/s на инстанс (зависит от железа и настройки). Горизонтальное масштабирование за load balancer. Базовое потребление памяти ~200 MB. Кэш с настраиваемым TTL и интервалом обновления; SDK кэшируют локально.

## Безопасность

Open-source сборка ставится у себя. Вход в UI — email и пароль админа или OAuth/OIDC SSO. Для API: JWT, Basic Auth, заголовок, cookie, OAuth/OIDC SSO. SAML в публичной сборке не включён. Данные: шифрование БД (SSL/TLS), self-hosted, без отправки во внешние сервисы. Подробнее: [Configuration](configuration.md#authentication-configuration).

## Конфигурация

Всё через переменные окружения. См. [Configuration](configuration.md). Конфиг-файлы пока не поддерживаются. Несколько окружений (dev/staging/prod): отдельные БД и инстансы или переменные окружения.

## Устранение неполадок

**Не запускается:** проверьте строку подключения к БД, доступность БД, порт 18000, переменные окружения.  
**Флаги не работают:** флаг включён в UI, SDK указывает на правильный URL, контекст entity совпадает с правилами таргетинга, SDK инициализирован.  
**Медленно:** пул соединений, кэш, сетевая задержка до БД, индексы. См. [Performance Optimizations](../features/performance-optimizations.md).

## Разработка и контрибьюция

Fork → ветка → изменения → pull request. См. [Contributing](contributing.md). Баги и фичи: [GitHub Issues](https://github.com/MaxLuxs/Flagent/issues) с описанием, шагами воспроизведения и окружением.

## Roadmap

**Уже есть в open-source сборке:** feature flags, A/B эксперименты, постепенные раскаты, таргетинг, admin UI, счётчики evaluation, список крашей, импорт/экспорт YAML/JSON, CLI, GitHub webhook, исходящие вебхуки, MCP и SDK для Kotlin, JavaScript/TypeScript, Swift, Python, Go и Java. Self-hosted: Smart Rollout, Anomaly Detection, OAuth/OIDC SSO, RBAC, audit log. Аутентификация: email/пароль админа, JWT, Basic, заголовок, cookie, OAuth/OIDC. В приватном модуле: multi-tenancy, billing, cloud signup. **В планах:** бинарный CLI, расширенная аналитика, .NET SDK, multi-region. SAML в публичной сборке не включён. См. [Roadmap](roadmap.md).

## Поддержка

- [GitHub Issues](https://github.com/MaxLuxs/Flagent/issues) — вопросы, баги, фичи
- [Документация](https://maxluxs.github.io/Flagent/guides/getting-started.md)
- [Примеры кода](https://github.com/MaxLuxs/Flagent/tree/main/samples)
- max.developer.luxs@gmail.com

## Лицензия

Apache License 2.0. Коммерческое использование разрешено. [LICENSE](https://github.com/MaxLuxs/Flagent/blob/main/LICENSE).

---

**Остались вопросы?** [Создайте issue](https://github.com/MaxLuxs/Flagent/issues) или напишите на max.developer.luxs@gmail.com.
