# Security Policy

## Supported Versions

We release security updates for the following versions:

| Version | Supported          |
| ------- | ------------------ |
| 1.x     | :white_check_mark: |
| < 1.0   | :x:                |

## Reporting a Vulnerability

If you discover a security vulnerability, please report it responsibly:

1. **Do not** open a public GitHub issue for security vulnerabilities.
2. **Email** [max.developer.luxs@gmail.com](mailto:max.developer.luxs@gmail.com) with:
   - Description of the vulnerability
   - Steps to reproduce
   - Affected versions
   - Suggested fix (if any)
3. We will acknowledge receipt within 48 hours.
4. We will provide a timeline for resolution and keep you updated.
5. After the fix is released, we will credit you in the security advisory (unless you prefer to remain anonymous).

## Response Timeline

- **Critical**: Response within 24–48 hours, fix within 7 days
- **High**: Response within 1 week, fix within 14 days
- **Medium/Low**: Response within 2 weeks, fix in next release cycle

## Security Practices

- **Dependencies**: We use Dependabot and regular security scans (CodeQL, Trivy).
- **Secrets**: Never commit API keys, tokens, or credentials. Use environment variables.
- **HTTPS**: All network communication uses HTTPS.
- **Auth**: API keys and tokens are validated on every request.

## Runtime defaults (0.2.0)

The published Docker image enables JWT (`FLAGENT_JWT_AUTH_ENABLED=true`) and does not bake an admin password or JWT secret. Startup fails if:

- JWT is enabled and `FLAGENT_JWT_AUTH_SECRET` is missing, shorter than 32 characters, or a known placeholder (`dev-secret-min-32-chars-required-for-jwt`, `change-me-in-production-min-32-chars`).
- Admin auth is enabled and `FLAGENT_ADMIN_PASSWORD` is empty or `admin`, unless `FLAGENT_ADMIN_PASSWORD_HASH` is set.

`FLAGENT_ALLOW_INSECURE_DEFAULTS=true` is a **local-only** escape hatch for the checks above. Do not set it in production.

GitHub webhooks require `FLAGENT_GITHUB_WEBHOOK_SECRET`; unsigned deliveries are rejected with 401. Auto-create of flags from pull requests defaults to off.

Bank review: [docs/guides/security-cis-bank.md](docs/guides/security-cis-bank.md) lists what this tree actually does. It is not a CIS certification.

## Runtime OS CVEs

The published image no longer uses `gcr.io/distroless/java25-debian13:nonroot`. That base stays on Debian trixie. Trivy scores it as debian 13, every High finding had an empty Fixed Version, and copying newer `.so` files into the same image did not clear those findings.

The runtime is now Temurin 25 on Debian forky packages, uid 65532, no shell. glibc is `2.44-6` and util-linux/`libuuid1` is `2.42.4-1`. Those versions are the Debian fixes for the previous High glibc and util-linux CVEs. libexpat is built from 2.11.0 plus `docker/expat-CVE-2026-137992.patch` (upstream PR 1537) because forky `2.11.0-2` is still marked vulnerable to CVE-2026-137992 and 2.12.0 is not released.

A local Trivy scan of that runtime on 2026-12-23 reported 0 OS findings. GitHub code scanning alerts stay open until a rebuilt image is published and rescanned. We do not dismiss them.

Debian forky is testing, not stable. Rebuild when trixie ships the same fixes and a Java 25 distroless image is rebuilt, or when forky/sid publishes a newer advisory.

Thanks for helping keep Flagent and our users safe.
