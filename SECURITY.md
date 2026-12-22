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

## Distroless OS CVEs

The runtime image is `gcr.io/distroless/java25-debian13:nonroot` (index `sha256:1824306a43ade0e23658a606e8b6bd4422778a5e5d437cfc7c4035dce32396ca`). Distroless has no apt. A Trivy finding with an empty Fixed Version cannot be patched in this repo until Debian trixie ships a fixed package and Google rebuilds the base image.

Scan of `ghcr.io/maxluxs/flagent:v0.2.1` (`sha256:9596cbff01cf8c4b204bb7e6859f8e18b69edb218ed44bc9656965e5d949abf3`) on 2026-12-22: Critical 0, High 11, Medium 34, Low 21. Every finding has an empty Fixed Version. Application JAR findings: 0.

Debian trixie packages in that image: `libuuid1` `2.41.5-0+deb13u1`, `libexpat1` `2.9.0-1~deb13u1`, `libc6`/`libc-bin` `2.41-12+deb13u6`. Trixie still marks the High util-linux, expat, and glibc CVEs vulnerable (no DSA). Rebuilding the same Dockerfile does not lower High.

GitHub code scanning alerts stay open. We do not dismiss them.

### Accepted risk (review by 2026-03-22)

Owner: Flagent maintainers. Review on 2026-03-22, or earlier if Debian trixie publishes a Fixed Version or distroless is rebuilt.

Compensating controls: distroless runtime, nonroot user, no shell, Compose drops capabilities and sets `no-new-privileges`. The image does not ship `mount` or `nsenter`. Scanner findings remain until the base packages move.

| CVE | Package | Installed | Severity | Why accepted |
| --- | --- | --- | --- | --- |
| CVE-2026-78410 | libuuid1 | 2.41.5-0+deb13u1 | High | No trixie Fixed Version |
| CVE-2026-78409 | libuuid1 | 2.41.5-0+deb13u1 | High | No trixie Fixed Version |
| CVE-2026-78408 | libuuid1 | 2.41.5-0+deb13u1 | High | No trixie Fixed Version |
| CVE-2026-76642 | libuuid1 | 2.41.5-0+deb13u1 | High | No trixie Fixed Version |
| CVE-2026-137992 | libexpat1 | 2.9.0-1~deb13u1 | High | No trixie Fixed Version |
| CVE-2026-118370 | libexpat1 | 2.9.0-1~deb13u1 | High | No trixie Fixed Version |
| CVE-2026-117610 | libexpat1 | 2.9.0-1~deb13u1 | High | No trixie Fixed Version |
| CVE-2026-115506 | libexpat1 | 2.9.0-1~deb13u1 | High | No trixie Fixed Version |
| CVE-2026-113351 | libexpat1 | 2.9.0-1~deb13u1 | High | No trixie Fixed Version |
| CVE-2026-146838 | libc6, libc-bin | 2.41-12+deb13u6 | High | No trixie Fixed Version |

Medium and Low findings on the same scan are the same class: empty Fixed Version on distroless OS packages (`libexpat1`, `libc6`/`libc-bin`, `gcc-14-base`/`libgcc-s1`/`libstdc++6`, `libuuid1`, `libbz2-1.0`, `libpng16-16t64`, `liblcms2-2`). They share this owner and review date.

When a Fixed Version appears, rebuild and republish the image. Do not keep this table after that rebuild.

Thanks for helping keep Flagent and our users safe.
