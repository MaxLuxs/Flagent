# Чеклист безопасности для банка

Это справка для проверки в закрытом контуре. Это не сертификация CIS и не аттестация 1.0.

Область: это дерево исходников. Таблица фиксирует то, что код делает сейчас.

Статусы:

- **Есть** — контроль есть в дереве и совпадает с указанным файлом.
- **Частично** — что-то есть, пробел назван.
- **Нет** — в этом дереве нет.
- **Принято** — известный остаточный риск с владельцем и датой пересмотра.

## Идентификация и доступ

| Контроль | Статус | Факт |
| --- | --- | --- |
| JWT в Docker включён, пароль admin не зашит | Есть | Образ ставит `FLAGENT_JWT_AUTH_ENABLED=true`. Старт падает без настоящего пароля admin и JWT secret, если нет `FLAGENT_ALLOW_INSECURE_DEFAULTS=true`. См. `SECURITY.md`. |
| JWT по умолчанию для процесса и jar | Частично | `FLAGENT_JWT_AUTH_ENABLED` по умолчанию `false`, чтобы локальный jar и CI могли стартовать. Процесс в prod вне Docker должен включить JWT. См. `docs/guides/configuration.md`. |
| Product-маршруты требуют management auth | Есть | Audit, change requests, environments, projects, список crash, anomaly, запись SSO закрыты `withManagementAuth`, когда JWT включён. |
| Пустая роль не даёт полный доступ | Есть | RBAC отклоняет отсутствующую роль, когда включён JWT management auth. |
| Публичный список SSO для входа | Есть | `GET /sso/providers` отдаёт публичный DTO (`toPublicDTO()`), без client secret. |
| Запись SSO-провайдера | Есть | `POST /sso/providers` и `/tenants/me/sso/providers` требуют management auth. |
| SAML | Нет | Публичная сборка отвечает 501. Используйте OAuth или OIDC. |
| Лимит попыток входа | Есть | `POST /auth/login` блокирует email после `FLAGENT_LOGIN_MAX_FAILURES` неудач. |
| Ключ ingest клиента | Есть | При включённом JWT POST crash/metrics/analytics требуют management auth или `FLAGENT_INGEST_KEY`. Android sample берёт `FLAGENT_INGEST_KEY` из окружения сборки. |

## Контроль изменений

| Контроль | Статус | Факт |
| --- | --- | --- |
| API change requests | Есть | Создание, approve, reject, apply. |
| UI change requests | Есть | Очередь, diff, approve, reject, apply. |
| Viewer не может approve | Есть | Действия записи у viewer скрыты; API по-прежнему проверяет RBAC. |
| Самостоятельный approve запрещён | Есть | Approve автором возвращает 409. |
| Включение в prod только через approved CR | Есть | Прямое переключение в окружении `prod` возвращает 409 и пишет `flag.enable_blocked`. Apply одобренного CR работает. |
| Editor не пишет флаги prod | Есть | Мутации MEMBER/EDITOR в prod возвращают 403. OWNER/ADMIN могут писать; включение всё равно требует CR. |
| Окно freeze | Есть | `PUT /api/v1/environments/{id}/freeze` требует причину. Запись флагов во время freeze возвращает 409. Причина есть в audit log. |
| Kill switch с причиной | Есть | `POST /api/v1/flags/{id}/kill` требует причину, пишет `flag.killed`, работает во время freeze и по-прежнему запрещает editor писать prod. |
| Срок pending CR | Есть | Pending и approved change requests старше `FLAGENT_CHANGE_REQUEST_TTL_HOURS` (по умолчанию 168) нельзя approve или apply. |
| UI environments | Есть | `EnvironmentsPage` показывает и создаёт окружения. |
| UI audit и экспорт JSON/CSV | Есть | Settings Audit и `GET /api/v1/audit-logs/export`. |

## Поставка

| Контроль | Статус | Факт |
| --- | --- | --- |
| Пин образа Compose / Helm / k8s | Есть | Compose, Helm и k8s по умолчанию берут `ghcr.io/maxluxs/flagent:v0.7.0`. |
| JWT в Helm и обязательные секреты | Есть | Chart включает JWT. Пароль и JWT secret по умолчанию пустые, не `changeme`. |
| runAsUser в Helm / k8s | Есть | Chart и `k8s/deployment.yaml` ставят `runAsUser`/`fsGroup` 65532. |
| TLS Postgres | Частично | `k8s/deployment.yaml` и `helm/flagent/values-prod.yaml` используют `sslmode=require`. В chart по умолчанию `disable`, потому что встроенный Postgres subchart без TLS. |
| Nonroot без командной оболочки | Есть | Образ: Temurin 25 на пакетах Debian forky, uid 65532, без командной оболочки. |
| CVE ОС образа | Есть | Таблица принятого риска distroless Debian 13 снята. `SECURITY.md` описывает образ на forky и патч libexpat. Алерты не закрываются. |
| SBOM и подпись образа | Есть | `release.yml` прикладывает `flagent-sbom.spdx.json`. `cd_docker.yml` подписывает digest через Cosign. Проверка: `docs/guides/image-verify.md`. |
| Скрипт backup | Есть | `backup-database.sh` и `restore-database.sh`, плюс `docs/guides/backup-restore.md`. |
| Runbook HA | Есть | `docs/guides/ha.md` описывает кэш evaluation на 60 с и лимиты на процесс. |
| Load-test gate на теге релиза | Есть | `release.yml` гоняет k6 evaluation до публикации. Порог остаётся p95 50 ms. |

## Наблюдаемость control plane

| Контроль | Статус | Факт |
| --- | --- | --- |
| Evaluation остаётся публичным | Есть | `/evaluation` в белом списке JWT. Так задумано. |
| Флаг eval debug | Есть | У jar по умолчанию `true`. Образ Docker, Compose, Helm и k8s ставят `FLAGENT_EVAL_DEBUG_ENABLED=false`. |
| SSE требует auth | Есть | `GET /api/v1/realtime/sse` за `withManagementAuth`, когда JWT включён. |
| `/docs` и `/openapi` | Есть | При включённом JWT `/docs` и `/openapi` требуют management credential. |
| Запрет SSRF для webhook | Есть | `WebhookUrlGuard` отклоняет loopback, private, link-local и metadata URL, если хост не в allowlist. |
| HMAC GitHub webhook | Есть | Неподписанные доставки GitHub возвращают 401, когда секрет задан. |
| Дашборды Grafana | Есть | `docker compose --profile grafana up -d` поднимает дашборды evaluation, metrics и anomaly из `infrastructure/grafana/dashboards`. |

## Локальное демо IdP

| Контроль | Статус | Факт |
| --- | --- | --- |
| Overlay Keycloak | Есть | `docker-compose.keycloak.yml` и `docs/guides/keycloak-demo.md`. |

## Чего этот чеклист не утверждает

- Проход CIS Benchmark, SOC 2 или подписанную аттестацию 1.0.
- Что Trivy High равен нулю.
- Что Kotlin CodeQL включён. Текущий CodeQL CLI отвергает Kotlin 2.5, поэтому workflow анализирует только Java.
- Что enforce списка лицензий зависимостей включён.

Пересматривайте страницу после merge указанного PR, когда Debian опубликует Fixed Version для принятых CVE, или перед установкой в банк.
