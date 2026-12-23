# Демо Keycloak

Локальный Flagent и Keycloak OIDC. Нужен Docker Compose.

```bash
export POSTGRES_PASSWORD=...
export FLAGENT_ADMIN_PASSWORD=...
export FLAGENT_JWT_AUTH_SECRET=...   # не короче 32 символов
export KEYCLOAK_ADMIN_PASSWORD=...
export FLAGENT_IMAGE=ghcr.io/maxluxs/flagent:v0.7.0

docker compose -f docker-compose.yml -f docker-compose.keycloak.yml up
```

Дождитесь ответа `http://localhost:18000/api/v1/health` и `http://localhost:8081`.

В Settings виден список SSO-провайдеров. Создать провайдер: `POST /sso/providers` или `/tenants/me/sso/providers`. Войдите как admin:

```bash
TOKEN=$(curl -s -X POST http://localhost:18000/auth/login \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"admin@local\",\"password\":\"$FLAGENT_ADMIN_PASSWORD\"}" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')

curl -s -X POST http://localhost:18000/sso/providers \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Keycloak",
    "type": "OIDC",
    "enabled": true,
    "metadata": "{\"issuer\":\"http://localhost:8081/realms/flagent\",\"clientId\":\"flagent-console\",\"clientSecret\":\"flagent-console-demo\"}"
  }'
```

1. Откройте `http://localhost:18000`. На странице входа есть Keycloak.
2. Войдите как `sso-user` / `sso-user-demo`.
3. Создайте флаг или переключите его.

Импортированный realm только для этого демо. Не используйте `flagent-console-demo` и `sso-user-demo` вне локального compose.
