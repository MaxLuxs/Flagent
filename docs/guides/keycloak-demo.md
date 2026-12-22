# Keycloak demo

Local Flagent + Keycloak OIDC. Needs Docker Compose.

```bash
export POSTGRES_PASSWORD=...
export FLAGENT_ADMIN_PASSWORD=...
export FLAGENT_JWT_AUTH_SECRET=...   # at least 32 characters
export KEYCLOAK_ADMIN_PASSWORD=...
export FLAGENT_IMAGE=ghcr.io/maxluxs/flagent:v0.2.1

docker compose -f docker-compose.yml -f docker-compose.keycloak.yml up
```

Wait until `http://localhost:18000/api/v1/health` and `http://localhost:8081` respond.

Settings lists SSO providers; creating one is `POST /sso/providers` (or `/tenants/me/sso/providers`). Sign in as admin, then:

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

1. Open `http://localhost:18000`. The login page lists Keycloak.
2. Sign in as `sso-user` / `sso-user-demo`.
3. Create or toggle a flag.

The imported realm is for this demo only. Do not reuse `flagent-console-demo` or `sso-user-demo` outside local compose.
