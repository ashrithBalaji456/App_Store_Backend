# Ashrith Labs — Personal App Store Backend

Production-ready modular monolith backend built with **Java 21** and **Spring Boot 3.4** to manage, showcase, version, track, and distribute applications and deployed websites.

## Features
- **Configurable Branding**: Platform name (`Ashrith Labs`), description, and base URL configurable via environment variables.
- **Admin Authentication & Security**: Email/password login with BCrypt, short-lived JWT access tokens, SHA-256 hashed rotating refresh tokens with family reuse revocation, role-based access control, CORS, SSRF URL validation, and rate limiting.
- **Application Registry**: Full CRUD for Android, Web, Desktop, Full-Stack, and Other applications; slug uniqueness; search & filtering by category, platform, type, and status; pagination & sorting; screenshots & featured ordering.
- **Version & Release Management**: SemVer and flexible version formats, immutable published version protection, release notes, multi-platform assets (APK, AAB, EXE, MSI, ZIP, DMG, DEB, etc.), and rollback (republish prior release or clone build into new version).
- **Optional GitHub Integration**: Connect repositories, sync metadata/commits/releases/tags via REST API with retry & rate-limit handling, receive verified `X-Hub-Signature-256` webhooks, and optional scheduled sync fallback. Releases default to `AVAILABLE` (never auto-published unless explicitly enabled).
- **Deployment Tracking**: Separate from app versioning—tracks Vercel, Render, Netlify, and Custom deployment webhooks + manual updates. Marks a deployment live only when `PRODUCTION` + `SUCCESS` is confirmed.
- **Unified Update Detection**: Compares optional client-reported `installedVersion` against latest published versions and includes live web deployment status.
- **Privacy-Safe Download Tracking**: Records download events (no IP addresses stored), increments asset/app counters, and prevents automated inflation via rate limiting.
- **OpenAPI / Swagger UI**: Grouped API documentation (`public`, `admin`, `auth`, `integrations`) at `/swagger-ui.html`.

---

## Quick Start (Local with Docker Compose)

1. Copy `.env.example` to `.env` and fill in `POSTGRES_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD`:
   ```bash
   cp .env.example .env
   ```
2. Start PostgreSQL and the backend:
   ```bash
   docker compose up --build
   ```
3. Verify health and API docs:
   - Health: `http://localhost:8080/actuator/health`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

---

## Running Locally with Maven

Ensure PostgreSQL is running and export required environment variables (or run with `SPRING_PROFILES_ACTIVE=dev`):

```bash
export SPRING_PROFILES_ACTIVE=dev
export JWT_SECRET="replace-with-at-least-32-character-secret-key"
export ADMIN_EMAIL="admin@ashrithlabs.dev"
export ADMIN_PASSWORD="StrongPassword123!"
mvn spring-boot:run
```

Run tests:
```bash
mvn test
```

---

## API Sections

| Group | Base Path | Access |
|---|---|---|
| Public Storefront | `/api/v1/public/**` | Public (no auth) |
| Authentication | `/api/v1/auth/**` | Public (`login`, `refresh`, `logout`) / Admin (`me`) |
| Admin APIs | `/api/v1/admin/**` | Bearer JWT (`ROLE_ADMIN` / `ROLE_SUPER_ADMIN`) |
| Webhooks | `/api/v1/integrations/webhooks/**` | Signature-verified (`X-Hub-Signature-256`, etc.) |
| Health & Info | `/actuator/health`, `/actuator/info` | Public |

---

## GitHub & Deployment Webhooks Setup

### GitHub Webhook
- **Payload URL**: `https://<your-domain>/api/v1/integrations/webhooks/github`
- **Content type**: `application/json`
- **Secret**: Set to match `GITHUB_WEBHOOK_SECRET`
- **Events**: `Releases` and `Pushes`

### Deployment Webhooks
- **Vercel**: `POST /api/v1/integrations/webhooks/deployments/vercel` (header `x-vercel-signature` with `VERCEL_WEBHOOK_SECRET`)
- **Render**: `POST /api/v1/integrations/webhooks/deployments/render` (header `Render-Signature` with `RENDER_WEBHOOK_SECRET`)
- **Netlify**: `POST /api/v1/integrations/webhooks/deployments/netlify` (header `X-Webhook-Signature` with `NETLIFY_WEBHOOK_SECRET`)
- **Custom / GitHub Actions**: `POST /api/v1/integrations/webhooks/deployments/custom` (header `X-Webhook-Signature: sha256=<hmac>` with `CUSTOM_WEBHOOK_SECRET`)

---

## Deploying to Render (Production)

1. Provision a **Managed PostgreSQL** instance on Render and copy its **Internal Database URL** (`DATABASE_URL`).
2. Create a new **Web Service** pointing to `Backend/` using the included `Dockerfile`.
3. Configure environment variables in Render:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DATABASE_URL` (Render's `postgresql://user:pass@host:5432/db` Internal Database URL works directly, or use `jdbc:postgresql://...` with `DATABASE_USERNAME` & `DATABASE_PASSWORD`)
   - `JWT_SECRET` (strong 64+ char random secret)
   - `ADMIN_EMAIL`, `ADMIN_PASSWORD` (remove or set `ADMIN_SEED_ENABLED=false` after initial bootstrap if preferred)
   - `APP_PLATFORM_NAME=Ashrith_Store`
   - `APP_BASE_URL` and `CORS_ALLOWED_ORIGINS` (your Vercel frontend URL)
   - `ALLOW_HTTP_URLS=false` and `URL_VALIDATION_RESOLVE_DNS=true`
4. Set Render's Health Check Path to `/actuator/health`.
5. Flyway migrations run automatically on startup.
