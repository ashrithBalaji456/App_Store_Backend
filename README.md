<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:6366F1,50:8B5CF6,100:EC4899&height=240&section=header&text=Ashrith%20Labs%20App%20Store&fontSize=52&fontColor=ffffff&animation=fadeIn&fontAlignY=36&desc=Backend%20API%20%7C%20Java%2021%20%7C%20Spring%20Boot%203.4%20%7C%20PostgreSQL&descAlignY=58&descSize=18" width="100%" alt="Ashrith Labs App Store Backend"/>

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&size=22&duration=3000&pause=900&color=8B5CF6&center=true&vCenter=true&width=780&height=50&lines=Personal+App+Store+Backend;Publish+%C2%B7+Version+%C2%B7+Track+%C2%B7+Distribute;JWT+%2B+rotating+refresh+tokens;GitHub+%26+deployment+webhooks;70+REST+handlers+%C2%B7+13+tables+%C2%B7+11+modules" alt="Animated tagline"/>

<br/>

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?style=for-the-badge)
![JWT](https://img.shields.io/badge/Auth-JWT%20%2B%20Refresh%20Rotation-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Multi--stage-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Swagger](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

**A production-minded, modular-monolith backend to publish, version, track and distribute your own apps and deployed websites.**

[🌐 Live Frontend](https://app-store-frontend-sigma.vercel.app/) · [🎨 Frontend Repo](https://github.com/ashrithBalaji456/App_Store_frontend) · [⚙️ Backend Repo](https://github.com/ashrithBalaji456/App_Store_Backend) · [📘 Architecture](docs/ARCHITECTURE.md) · [📖 Code Guide](Code_Explanation.md)

</div>

---

## 📑 Table of Contents

<details open>
<summary><b>Click to collapse / expand</b></summary>

1. [Overview](#-overview)
2. [Live Links](#-live-links)
3. [Feature Map](#-feature-map)
4. [Tech Stack](#-tech-stack)
5. [Architecture](#-architecture)
6. [Request Lifecycle](#-request-lifecycle)
7. [Security Workflows](#-security-workflows)
8. [Core Domain Workflows](#-core-domain-workflows)
9. [Integrations: GitHub and Deployments](#-integrations-github-and-deployments)
10. [Data Model](#-data-model)
11. [API Reference](#-api-reference)
12. [Project Statistics and Data Charts](#-project-statistics-and-data-charts)
13. [Getting Started](#-getting-started)
14. [Configuration Reference](#-configuration-reference)
15. [Deployment](#-deployment)
16. [Testing](#-testing)
17. [Error Model](#-error-model)
18. [Project Structure](#-project-structure)
19. [Author](#-author)

</details>

---

## ✨ Overview

**Ashrith Labs App Store** is a personal application marketplace. The owner (an admin) registers apps, uploads release metadata and download assets, connects GitHub repositories, and tracks website deployments. Visitors browse a public storefront, download published builds, and installed clients can ask the API whether an update exists.

> **Design goals** (taken from the project's own architecture notes): stateless REST under `/api/v1`, strict separation of public / admin / webhook surfaces, UTC timestamps and UUID keys everywhere, transactional multi-entity mutations, and resilient, SSRF-safe external calls.

```mermaid
flowchart LR
    classDef core fill:#6366F1,stroke:#4338CA,color:#fff,stroke-width:2px
    classDef ext fill:#EC4899,stroke:#BE185D,color:#fff
    classDef data fill:#10B981,stroke:#047857,color:#fff
    classDef user fill:#F59E0B,stroke:#B45309,color:#111

    V["👤 Visitors"]:::user
    AD["🛠️ Admin client"]:::user
    IC["📱 Installed apps"]:::user
    FE["🎨 React Frontend<br/>Vercel"]:::ext
    API["⚙️ Spring Boot API<br/>/api/v1"]:::core
    DB[("🗄️ PostgreSQL")]:::data
    GH["🐙 GitHub<br/>REST API and webhooks"]:::ext
    DP["🚀 Vercel / Render / Netlify / Custom CI"]:::ext
    AS["📦 Asset hosts<br/>GitHub Releases, S3, GCS, R2, any HTTPS URL"]:::ext

    V --> FE
    AD --> FE
    FE -->|"HTTPS JSON"| API
    IC -->|"update check"| API
    API <-->|"JPA + Flyway"| DB
    API <-->|"sync releases and commits"| GH
    GH -->|"signed webhook"| API
    DP -->|"signed deployment webhook"| API
    API -.->|"302 redirect or proxy stream"| AS
```

---

## 🔗 Live Links

| What | Link |
|---|---|
| 🌐 **Live frontend (Vercel)** | https://app-store-frontend-sigma.vercel.app/ |
| 🎨 Frontend repository | https://github.com/ashrithBalaji456/App_Store_frontend |
| ⚙️ Backend repository | https://github.com/ashrithBalaji456/App_Store_Backend |
| 🧪 Backend API (Render, as referenced in `Code_Explanation.md`) | https://app-store-backend-2r23.onrender.com |
| 📚 Swagger UI | `<backend-url>/swagger-ui.html` |
| ❤️ Health probe | `<backend-url>/actuator/health` or `<backend-url>/api/v1/health` |

> 💤 Free-tier hosts may sleep when idle, so the first request after a pause can be slow.

---

## 🧩 Feature Map

```mermaid
mindmap
  root((App Store Backend))
    Security
      BCrypt cost 12
      Short lived JWT
      Rotating refresh tokens
      Family reuse revocation
      Role based access
      SSRF URL validation
      Rate limiting
    Application Registry
      Android Web Desktop Full Stack Other
      Unique slugs
      Search filter sort paginate
      Screenshots
      Featured ordering
      Categories
    Versions and Releases
      SemVer and flexible formats
      Immutable published versions
      Release notes
      Rollback by republish or clone
    Assets
      APK AAB EXE MSI ZIP DMG DEB AppImage
      SHA 256 checksums
      Multiple storage providers
    GitHub
      Connect repository
      Sync commits releases tags
      Verified webhooks
      Optional scheduled sync
    Deployments
      Vercel Render Netlify Custom
      Live only on PRODUCTION and SUCCESS
    Updates and Downloads
      Installed version compare
      Privacy safe events
      Redirect or stream
    Ops
      OpenAPI Swagger UI
      Actuator health
      Docker and Compose
      Flyway migrations
```

| Capability | Details |
|---|---|
| 🔐 **Admin auth** | Email + password (BCrypt, cost 12), JWT access token (default 15 min), SHA-256-hashed rotating refresh tokens (default 7 days) with token-family reuse detection |
| 🗂️ **Application registry** | CRUD for `ANDROID_APPLICATION`, `WEB_APPLICATION`, `DESKTOP_APPLICATION`, `FULL_STACK_APPLICATION`, `OTHER`; slug uniqueness; filters by category, platform, type, featured; pagination and sorting; screenshots; featured ordering |
| 🏷️ **Releases** | Version numbers validated by `VersionValidator`; published versions are immutable; release notes; rollback (republish a prior release or clone it into a new version) |
| 📦 **Assets** | File types `APK, AAB, EXE, MSI, ZIP, DMG, DEB, APPIMAGE, OTHER`; platforms `ANDROID, WINDOWS, MACOS, LINUX, WEB, CROSS_PLATFORM, OTHER`; optional SHA-256 checksum and size |
| 🐙 **GitHub integration** | Connect repo, sync metadata/commits/releases/tags with timeouts and retry, receive `X-Hub-Signature-256` webhooks, optional cron sync. Releases land as `AVAILABLE` and are never auto-published unless `autoPublishReleases` is on |
| 🚀 **Deployment tracking** | Separate from app versioning. Providers `VERCEL, RENDER, NETLIFY, GITHUB_PAGES, CLOUDFLARE_PAGES, CUSTOM, MANUAL`. A site counts as live only when a **PRODUCTION** deployment reports **SUCCESS** |
| 🔄 **Update detection** | Compares an optional client-reported `installedVersion` with the latest published version and includes web deployment status |
| 📥 **Download tracking** | Records an event per download (no IP stored), increments asset and app counters, rate limited against inflation |
| 📘 **API docs** | Springdoc OpenAPI with Swagger UI at `/swagger-ui.html` |

---

## 🛠️ Tech Stack

| Layer | Technology | Version (from `pom.xml` / compose) |
|---|---|---|
| Language | Java | 21 |
| Framework | Spring Boot (Web, Security, Data JPA, Validation, Actuator) | 3.4.3 |
| Database | PostgreSQL | `postgres:16-alpine` in Docker Compose |
| Migrations | Flyway (`flyway-core`, `flyway-database-postgresql`) | managed by Spring Boot BOM |
| JWT | JJWT (`jjwt-api`, `-impl`, `-jackson`) | 0.12.6 |
| API docs | springdoc-openapi (webmvc-ui) | 2.8.5 |
| Testing | Spring Boot Test, Spring Security Test, Testcontainers, H2, OkHttp MockWebServer | MockWebServer 4.12.0 |
| Packaging | Multi-stage Dockerfile (`maven:3.9.9-eclipse-temurin-21-alpine` → `eclipse-temurin:21-jre-alpine`) | — |

---

## 🏛️ Architecture

The backend is a **modular monolith**: one deployable Spring Boot app with strict package boundaries per domain module.

### Layered view

```mermaid
flowchart TB
    classDef edge fill:#F59E0B,stroke:#B45309,color:#111
    classDef web fill:#6366F1,stroke:#4338CA,color:#fff
    classDef svc fill:#8B5CF6,stroke:#6D28D9,color:#fff
    classDef repo fill:#EC4899,stroke:#BE185D,color:#fff
    classDef db fill:#10B981,stroke:#047857,color:#fff
    classDef cross fill:#334155,stroke:#0F172A,color:#fff

    C["Clients<br/>browser / admin / CI / GitHub"]:::edge
    subgraph SEC["Security filter chain"]
        RL["RateLimitFilter"]:::cross
        JW["JwtAuthenticationFilter"]:::cross
    end
    subgraph WEB["Controllers - REST + OpenAPI"]
        PC["Public controllers<br/>/api/v1/public/**"]:::web
        AC["Admin controllers<br/>/api/v1/admin/**"]:::web
        AU["AuthController<br/>/api/v1/auth/**"]:::web
        WC["WebhookController<br/>/api/v1/integrations/webhooks/**"]:::web
    end
    subgraph SV["Services - business rules, @Transactional"]
        S1["Application / Category / Dashboard"]:::svc
        S2["Version / Asset"]:::svc
        S3["GitHub / Deployment / Webhook"]:::svc
        S4["Update / Download / Auth"]:::svc
    end
    subgraph RP["Repositories - Spring Data JPA"]
        R1["Repositories + Specifications"]:::repo
    end
    DB[("PostgreSQL<br/>Flyway V1-V3")]:::db
    EX["GlobalExceptionHandler<br/>ApiErrorResponse"]:::cross

    C --> RL --> JW --> WEB
    PC --> SV
    AC --> SV
    AU --> SV
    WC --> SV
    SV --> R1 --> DB
    SV -.->|"domain exceptions"| EX
```

### Domain modules at a glance

| Module | Responsibility | Main classes |
|---|---|---|
| `auth` | Admin accounts, JWT, refresh-token rotation, bootstrap admin | `AuthService`, `JwtService`, `SecurityConfig`, `AdminBootstrapRunner` |
| `application` | App registry, categories, screenshots, dashboard stats, sitemap | `ApplicationService`, `CategoryService`, `DashboardStatsService` |
| `version` | Version lifecycle, release notes, rollback | `VersionService`, `ApplicationVersion` |
| `asset` | Downloadable files per version | `AssetService`, `ApplicationAsset` |
| `github` | Repo connection, sync, retry client, scheduled job | `GitHubIntegrationService`, `GitHubApiClient`, `GitHubScheduledSyncJob` |
| `deployment` | Deployment records and provider webhook parsers | `DeploymentService`, `Vercel/Render/Netlify/CustomDeploymentWebhookParser` |
| `update` | Unified update detection | `UpdateDetectionService` |
| `download` | Download events, redirect or streamed delivery | `DownloadService`, `AssetProxyStreamService` |
| `webhook` | Signature verification and audit trail | `WebhookService`, `WebhookSignatureVerifier` |
| `common` | Rate limit, SSRF guard, validation, error model | `RateLimitFilter`, `UrlValidationService`, `GlobalExceptionHandler` |
| `config` | Properties binding, CORS, OpenAPI, cloud DB URL translation | `AppProperties`, `CorsConfig`, `DatabaseUrlEnvironmentPostProcessor` |

### Module dependency view

```mermaid
flowchart LR
    classDef m fill:#6366F1,stroke:#4338CA,color:#fff
    classDef c fill:#334155,stroke:#0F172A,color:#fff
    AUTH[auth]:::m
    APP[application]:::m
    VER[version]:::m
    AST[asset]:::m
    GHM[github]:::m
    DEP[deployment]:::m
    UPD[update]:::m
    DWN[download]:::m
    WHK[webhook]:::m
    CMN[common]:::c

    VER --> APP
    AST --> VER
    GHM --> APP
    GHM --> VER
    GHM --> AST
    DEP --> APP
    DEP --> GHM
    UPD --> APP
    UPD --> VER
    UPD --> AST
    DWN --> VER
    DWN --> AST
    DWN --> APP
    WHK --> GHM
    WHK --> DEP
    AUTH --> CMN
    APP --> CMN
    VER --> CMN
```

> Arrows show "uses". They are derived from the service constructors (for example `VersionService` depends on `ApplicationService`, `DeploymentService` uses `GitHubRepositoryRepository`, `WebhookService` calls `GitHubIntegrationService` and `DeploymentService`).

---

## 🔁 Request Lifecycle

```mermaid
flowchart TD
    classDef ok fill:#10B981,stroke:#047857,color:#fff
    classDef bad fill:#EF4444,stroke:#B91C1C,color:#fff
    classDef step fill:#6366F1,stroke:#4338CA,color:#fff
    classDef dec fill:#F59E0B,stroke:#B45309,color:#111

    R(["HTTP request"]):::step --> CORS["CORS check<br/>CORS_ALLOWED_ORIGINS"]:::step
    CORS --> P{"Rate-limited path?<br/>login/refresh, public download or file, webhook POST"}:::dec
    P -- yes --> Q{"Within window quota?"}:::dec
    Q -- no --> E429["429 RATE_LIMIT_EXCEEDED<br/>Retry-After header"]:::bad
    Q -- yes --> JWT
    P -- no --> JWT["JwtAuthenticationFilter<br/>reads Bearer token if present"]:::step
    JWT --> Z{"Authorization rule"}:::dec
    Z -- "permitAll list" --> CTRL
    Z -- "/api/v1/admin/** or /actuator/**" --> ROLE{"ROLE_ADMIN or ROLE_SUPER_ADMIN?"}:::dec
    Z -- "anything else" --> AUTHD{"Authenticated?"}:::dec
    ROLE -- no --> E401["401 or 403 JSON error"]:::bad
    AUTHD -- no --> E401
    ROLE -- yes --> CTRL
    AUTHD -- yes --> CTRL
    CTRL["Controller<br/>bean validation"]:::step --> SVC["Service<br/>@Transactional business rules"]:::step
    SVC --> REPO["Repository / Specification"]:::step --> DB[("PostgreSQL")]:::ok
    SVC -. "exception" .-> GEH["GlobalExceptionHandler"]:::bad --> ERR["ApiErrorResponse JSON"]:::bad
    SVC --> DTO["Mapper to DTO"]:::step --> OK(["200/201/204 JSON"]):::ok
```

Stateless by design: `SessionCreationPolicy.STATELESS`, CSRF disabled (token-based API), and Hibernate runs with `ddl-auto: validate` so **only Flyway changes the schema**.

---

## 🔐 Security Workflows

### 1. Login

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant API as AuthController
    participant S as AuthService
    participant DB as PostgreSQL

    Admin->>API: POST /api/v1/auth/login (email, password)
    Note over API: Rate limit: 10 requests per 60s by default
    API->>S: login(request, userAgent)
    S->>DB: find admin by email (case-insensitive)
    alt unknown email, disabled account or wrong password
        S-->>Admin: 401 Invalid email or password
    else credentials valid
        S->>DB: update last_login_at
        S->>S: new family_id, 48 random bytes as refresh token
        S->>DB: store SHA-256 hash of refresh token (never the raw token)
        S-->>Admin: Bearer access JWT (900s) + refresh token (7 days) + profile
    end
```

### 2. Refresh-token rotation and reuse detection

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant S as AuthService
    participant DB as PostgreSQL

    Client->>S: POST /api/v1/auth/refresh (refresh token)
    S->>DB: lookup by SHA-256 hash
    alt hash not found
        S-->>Client: 401 Invalid refresh token
    else token already revoked (REUSE)
        S->>DB: revoke ALL tokens in the same family
        S-->>Client: 401 Refresh token has been revoked
    else token expired
        S->>DB: mark token revoked
        S-->>Client: 401 Refresh token has expired
    else admin disabled
        S-->>Client: 401 Administrator account is disabled
    else valid
        S->>DB: insert new token (same family_id)
        S->>DB: revoke old token, set replaced_by_token_id
        S-->>Client: new access JWT + new refresh token
    end
```

The refresh-token lifecycle as a state machine:

```mermaid
stateDiagram-v2
    [*] --> Active: issued at login or rotation
    Active --> Revoked: rotated on refresh
    Active --> Revoked: logout
    Active --> Revoked: expired token used
    Revoked --> FamilyRevoked: revoked token presented again
    FamilyRevoked --> [*]
    Active --> [*]: expires_at passes
```

### 3. Access control matrix

| Zone | Path pattern | Who can call it |
|---|---|---|
| Public storefront | `/api/v1/public/**` | Anyone |
| Health / docs | `/`, `/health`, `/api/v1/health`, `/actuator/health/**`, `/actuator/info`, `/v3/api-docs/**`, `/swagger-ui/**` | Anyone |
| Auth entry | `/api/v1/auth/login`, `/refresh`, `/logout` | Anyone (rate-limited) |
| Webhooks | `/api/v1/integrations/webhooks/**` | Anyone, but HMAC signature is verified inside the service |
| Current profile | `/api/v1/auth/me` | Any authenticated admin |
| Admin API and other actuator endpoints | `/api/v1/admin/**`, `/actuator/**` | `ROLE_ADMIN` or `ROLE_SUPER_ADMIN` |

### 4. SSRF-safe URL validation

Every external URL saved by the API (release URLs, asset URLs, website URLs, and so on) passes through `UrlValidationService`.

```mermaid
flowchart TD
    classDef bad fill:#EF4444,stroke:#B91C1C,color:#fff
    classDef ok fill:#10B981,stroke:#047857,color:#fff
    classDef dec fill:#F59E0B,stroke:#B45309,color:#111
    U(["Candidate URL"]) --> B{"Blank?"}:::dec
    B -- yes --> X1["400 must not be blank"]:::bad
    B -- no --> SC{"Scheme https<br/>or http when ALLOW_HTTP_URLS=true?"}:::dec
    SC -- no --> X2["400 wrong scheme"]:::bad
    SC -- yes --> CR{"Embedded user:pass?"}:::dec
    CR -- yes --> X3["400 no credentials allowed"]:::bad
    CR -- no --> H{"Host blocked?<br/>localhost, metadata.google.internal, 169.254.169.254, .local, .internal, .localhost"}:::dec
    H -- yes --> X4["400 restricted host"]:::bad
    H -- no --> IP{"Literal private / loopback / link-local IP?"}:::dec
    IP -- yes --> X5["400 restricted IP"]:::bad
    IP -- no --> DNS{"URL_VALIDATION_RESOLVE_DNS=true?"}:::dec
    DNS -- yes --> RS{"Every resolved address public?"}:::dec
    RS -- no --> X6["400 resolves to private or internal IP"]:::bad
    RS -- yes --> OK(["URL accepted"]):::ok
    DNS -- no --> OK
```

### 5. Rate limiting

A fixed-window counter keyed by a **SHA-256-truncated hash** of the client IP (first `X-Forwarded-For` value, otherwise the remote address). Responses carry `X-RateLimit-Limit` and `X-RateLimit-Remaining`; blocked calls get `429` and `Retry-After`.

| Policy | Applies to | Default limit | Window |
|---|---|---|---|
| `LOGIN` | `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh` | 10 | 60 s |
| `DOWNLOAD` | `/api/v1/public/**` paths ending in `/download` or `/file` | 30 | 60 s |
| `WEBHOOK` | `POST /api/v1/integrations/webhooks/**` | 60 | 60 s |

> ⚠️ **Scaling note:** counters live in an in-memory `ConcurrentHashMap`, so limits are per instance. If you run several replicas, move the counters to a shared store such as Redis.

---

## 🧭 Core Domain Workflows

### Application lifecycle

```mermaid
stateDiagram-v2
    direction LR
    [*] --> DRAFT: create (initial status from request)
    [*] --> PUBLISHED: create with status PUBLISHED
    DRAFT --> PUBLISHED: POST /{id}/publish
    PUBLISHED --> DRAFT: POST /{id}/unpublish
    DRAFT --> ARCHIVED: POST /{id}/archive
    PUBLISHED --> ARCHIVED: POST /{id}/archive (featured reset to false)
    ARCHIVED --> PUBLISHED: POST /{id}/publish
    note right of PUBLISHED
        Only PUBLISHED apps appear
        in /api/v1/public/**
    end note
```

### Version lifecycle

```mermaid
stateDiagram-v2
    direction LR
    [*] --> DRAFT: admin creates version
    [*] --> AVAILABLE: GitHub release synced (auto-publish off)
    [*] --> PUBLISHED: created as PUBLISHED, or GitHub auto-publish on
    DRAFT --> PUBLISHED: publish
    AVAILABLE --> PUBLISHED: publish
    PUBLISHED --> PUBLISHED: republish (rollback to an earlier published build)
    note right of PUBLISHED
        Immutable: cannot be edited or deleted.
        Create a new version or roll back instead.
    end note
    note left of DRAFT
        ARCHIVED exists in the enum and is
        rejected for create and publish, but no
        endpoint currently sets it.
    end note
```

### Rollback decision flow

```mermaid
flowchart TD
    classDef bad fill:#EF4444,stroke:#B91C1C,color:#fff
    classDef ok fill:#10B981,stroke:#047857,color:#fff
    classDef dec fill:#F59E0B,stroke:#B45309,color:#111
    classDef step fill:#6366F1,stroke:#4338CA,color:#fff
    S(["POST /admin/apps/{id}/versions/rollback<br/>targetVersionId, optional newVersionNumber"]) --> N{"newVersionNumber provided?"}:::dec
    N -- no --> T{"Target already PUBLISHED?"}:::dec
    T -- no --> E1["409-style InvalidState<br/>needs a previously published version<br/>or a newVersionNumber"]:::bad
    T -- yes --> P1["Republish target<br/>move current-published pointer"]:::ok
    N -- yes --> D{"Version number already exists?"}:::dec
    D -- yes --> E2["Duplicate resource error"]:::bad
    D -- no --> C["Clone target into DRAFT<br/>copy notes, min-supported version, source_version_id"]:::step
    C --> A["Copy all assets to the clone<br/>file, type, platform, size, URL, storage, SHA-256"]:::step
    A --> I{"publishImmediately<br/>default true"}:::dec
    I -- yes --> P2["Publish the clone"]:::ok
    I -- no --> K["Return DRAFT clone"]:::ok
```

### Download flow (privacy-safe)

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant C as PublicDownloadController
    participant D as DownloadService
    participant DB as PostgreSQL
    participant H as Asset host

    User->>C: GET /api/v1/public/assets/{assetId}/download
    Note over C: Rate limit 30/60s. Optional X-Anonymous-Session header
    C->>D: recordAndResolveDownload(assetId, session)
    D->>DB: load asset, version, app
    alt app or version not PUBLISHED
        D-->>User: 404 not publicly available
    else published
        D->>DB: insert download_event (no IP address)
        D->>DB: asset.download_count + 1
        D->>DB: application.total_downloads + 1
        alt redirect=true (default)
            C-->>User: 302 to asset download_url
            User->>H: fetch file
        else redirect=false
            C-->>User: JSON link metadata
        end
    end
    Note over User,C: /assets/{id}/file instead streams the file via the API<br/>with a branded Content-Disposition filename
```

### Update detection

```mermaid
flowchart TD
    classDef ok fill:#10B981,stroke:#047857,color:#fff
    classDef dec fill:#F59E0B,stroke:#B45309,color:#111
    classDef step fill:#6366F1,stroke:#4338CA,color:#fff
    Q(["GET /public/apps/{slug}/updates?installedVersion=1.2.0&platform=ANDROID<br/>POST /public/updates/check for a batch"]) --> L["Resolve latest PUBLISHED version"]:::step
    L --> A["Collect assets, filtered by platform if given"]:::step
    A --> IV{"installedVersion provided<br/>and a latest version exists?"}:::dec
    IV -- yes --> CMP["VersionValidator.isUpdateAvailable<br/>updateAvailable = true or false"]:::step
    IV -- no --> NUL["updateAvailable = null"]:::step
    CMP --> W
    NUL --> W["webDeployment.live = lastDeploymentStatus is SUCCESS"]:::step
    W --> R(["AppUpdateInfoResponse<br/>latestVersion, minimumSupportedVersion, releaseNotes, downloadAssets, webDeployment"]):::ok
```

---

## 🔌 Integrations: GitHub and Deployments

### GitHub release → store release

```mermaid
sequenceDiagram
    autonumber
    participant GH as GitHub
    participant WC as WebhookController
    participant WS as WebhookService
    participant SIG as WebhookSignatureVerifier
    participant GI as GitHubIntegrationService
    participant DB as PostgreSQL
    actor Admin

    GH->>WC: POST /api/v1/integrations/webhooks/github (X-Hub-Signature-256)
    WC->>WS: handleGitHubWebhook(raw body, delivery id, signature)
    WS->>SIG: HMAC-SHA256 with GITHUB_WEBHOOK_SECRET (constant-time compare)
    alt signature invalid or missing
        WS->>DB: save webhook_event (FAILED, signature_valid=false)
        WS-->>GH: 401 Invalid webhook signature
    else valid
        WS->>GI: processGitHubWebhook(event type, payload)
        Note over GI: Handles "release" and "push" events
        GI->>DB: upsert version from tag (v1.2.0 becomes 1.2.0)
        GI->>DB: sync release assets (validated URLs, provider GITHUB_RELEASE)
        alt autoPublishReleases = true
            GI->>DB: status PUBLISHED, move current pointer
        else default
            GI->>DB: status AVAILABLE (never auto-published)
        end
        WS->>DB: save webhook_event (PROCESSED or IGNORED)
        WS-->>GH: 200 receipt (event id, status)
    end
    Admin->>DB: later: publish the AVAILABLE version when ready
```

Already **PUBLISHED** versions are never overwritten by a sync (`UpsertOutcome.SKIPPED`).

### GitHub sync status and API resilience

```mermaid
stateDiagram-v2
    direction LR
    [*] --> CONNECTED: POST /github/connect
    CONNECTED --> SYNCING: sync (manual or cron)
    SYNCED --> SYNCING: sync again
    FAILED --> SYNCING: retry sync
    SYNCING --> SYNCED: commits, releases, tags fetched
    SYNCING --> FAILED: error recorded in last_sync_error
    CONNECTED --> DISCONNECTED: DELETE /github
    SYNCED --> DISCONNECTED: DELETE /github
    FAILED --> DISCONNECTED: DELETE /github
    DISCONNECTED --> [*]
```

```mermaid
flowchart LR
    classDef bad fill:#EF4444,stroke:#B91C1C,color:#fff
    classDef ok fill:#10B981,stroke:#047857,color:#fff
    classDef dec fill:#F59E0B,stroke:#B45309,color:#111
    CALL["GitHub REST call<br/>connect timeout 5s, read timeout 10s"] --> RES{"Response"}:::dec
    RES -- "2xx" --> OK["Return data"]:::ok
    RES -- "429 or 403 with rate limit exhausted" --> RLE["ExternalIntegrationException<br/>rate limit, includes X-RateLimit-Reset"]:::bad
    RES -- "401 / 403" --> AUTHF["ExternalIntegrationException<br/>auth or access problem"]:::bad
    RES -- "5xx or network error" --> RT{"Attempts left?<br/>GITHUB_MAX_RETRIES default 2"}:::dec
    RT -- yes --> BO["Backoff 200ms x attempt"] --> CALL
    RT -- no --> FAIL["ExternalIntegrationException"]:::bad
```

### Deployment tracking

```mermaid
sequenceDiagram
    autonumber
    participant P as Vercel / Render / Netlify / Custom CI
    participant WC as WebhookController
    participant WS as WebhookService
    participant DS as DeploymentService
    participant PR as Provider parser
    participant DB as PostgreSQL

    P->>WC: POST /api/v1/integrations/webhooks/deployments/{provider}
    WC->>WS: handleDeploymentWebhook(provider, body, signature)
    WS->>WS: verify provider HMAC signature
    alt invalid
        WS->>DB: save webhook_event FAILED
        WS-->>P: 401
    else valid
        WS->>DS: processDeploymentWebhook
        DS->>PR: parse payload to status, environment, commit, URL
        DS->>DB: resolve target app, upsert deployment (provider + provider_deployment_id unique)
        opt environment = PRODUCTION and status = SUCCESS
            DS->>DB: update application last_deployment_* snapshot
        end
        WS->>DB: save webhook_event PROCESSED or IGNORED
        WS-->>P: 200 receipt
    end
```

| Provider | Endpoint suffix | Header (per project README) | Signature check in `WebhookSignatureVerifier` |
|---|---|---|---|
| GitHub | `/github` | `X-Hub-Signature-256` | HMAC-SHA256, `sha256=<hex>` |
| Vercel | `/deployments/vercel` | `x-vercel-signature` | HMAC-SHA1 hex |
| Render | `/deployments/render` | `Render-Signature` | HMAC-SHA256, plain or timestamped (`t=…,v1=…`) |
| Netlify | `/deployments/netlify` | `X-Webhook-Signature` | HMAC-SHA256 |
| Custom / CI | `/deployments/custom` | `X-Webhook-Signature: sha256=<hmac>` | HMAC-SHA256 |

```mermaid
stateDiagram-v2
    direction LR
    [*] --> QUEUED
    QUEUED --> BUILDING
    BUILDING --> SUCCESS
    BUILDING --> FAILED
    QUEUED --> CANCELED
    BUILDING --> CANCELED
    SUCCESS --> [*]
    FAILED --> [*]
    CANCELED --> [*]
    note right of SUCCESS
        "Live" requires environment PRODUCTION
        plus status SUCCESS. PREVIEW and
        STAGING never change the live snapshot.
    end note
```

> The diagram shows the typical progression of `DeploymentStatus`; statuses are reported by providers or set by an admin via `PATCH /admin/deployments/{id}/status`.

### Webhook processing outcomes

```mermaid
flowchart LR
    classDef ok fill:#10B981,stroke:#047857,color:#fff
    classDef bad fill:#EF4444,stroke:#B91C1C,color:#fff
    classDef neu fill:#64748B,stroke:#334155,color:#fff
    RCV["RECEIVED"]:::neu --> V{"Signature valid?"}
    V -- no --> F1["FAILED + 401"]:::bad
    V -- yes --> PR{"Processed?"}
    PR -- "matched an application" --> OKP["PROCESSED"]:::ok
    PR -- "nothing to do / no matching app" --> IG["IGNORED"]:::neu
    PR -- "exception" --> F2["FAILED + 400"]:::bad
```

Every delivery is stored in `webhook_events` (source, event type, delivery id, `signature_valid`, status, payload) and is viewable by admins at `GET /api/v1/admin/webhooks/events`.

---

## 🗄️ Data Model

13 tables, created by `V1__init.sql`; categories are seeded by `V2` (5 defaults) and `V3` (marketplace categories such as Productivity, Utilities, Education, Health & Fitness, Travel, Entertainment, Other). All primary keys are `UUID`, all timestamps are `TIMESTAMPTZ` in UTC.

```mermaid
erDiagram
    ADMIN_USERS ||--o{ REFRESH_TOKENS : has
    APPLICATION_CATEGORIES ||--o{ APPLICATIONS : categorizes
    APPLICATIONS ||--o{ APPLICATION_SCREENSHOTS : shows
    APPLICATIONS ||--o{ APPLICATION_TAGS : tagged
    APPLICATIONS ||--o{ APPLICATION_PLATFORMS : supports
    APPLICATIONS ||--o{ APPLICATION_VERSIONS : releases
    APPLICATIONS ||--o| GITHUB_REPOSITORIES : connects
    APPLICATIONS ||--o{ DEPLOYMENTS : tracks
    APPLICATIONS ||--o{ DOWNLOAD_EVENTS : logs
    APPLICATIONS ||--o{ WEBHOOK_EVENTS : references
    APPLICATION_VERSIONS ||--o{ APPLICATION_ASSETS : contains
    APPLICATION_VERSIONS ||--o{ DOWNLOAD_EVENTS : counted_in
    APPLICATION_ASSETS ||--o{ DOWNLOAD_EVENTS : counted_in

    ADMIN_USERS {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar role
        boolean enabled
        timestamptz last_login_at
    }
    REFRESH_TOKENS {
        uuid id PK
        uuid admin_user_id FK
        varchar token_hash UK
        uuid family_id
        boolean revoked
        uuid replaced_by_token_id
        timestamptz expires_at
    }
    APPLICATION_CATEGORIES {
        uuid id PK
        varchar name UK
        varchar slug UK
        int display_order
    }
    APPLICATIONS {
        uuid id PK
        varchar slug UK
        varchar application_type
        varchar status
        boolean featured
        uuid category_id FK
        varchar current_published_version
        varchar last_deployment_status
        bigint total_downloads
    }
    APPLICATION_VERSIONS {
        uuid id PK
        uuid application_id FK
        varchar version_number
        varchar status
        uuid source_version_id
        varchar github_release_tag
        timestamptz published_at
    }
    APPLICATION_ASSETS {
        uuid id PK
        uuid version_id FK
        varchar file_type
        varchar platform
        varchar download_url
        varchar sha256_checksum
        bigint download_count
    }
    GITHUB_REPOSITORIES {
        uuid id PK
        uuid application_id FK
        varchar owner
        varchar repo_name
        varchar sync_status
        boolean auto_publish_releases
    }
    DEPLOYMENTS {
        uuid id PK
        uuid application_id FK
        varchar provider
        varchar environment
        varchar status
        varchar provider_deployment_id
    }
    DOWNLOAD_EVENTS {
        uuid id PK
        uuid application_id FK
        uuid version_id FK
        uuid asset_id FK
        varchar anonymous_session_id
        timestamptz downloaded_at
    }
    WEBHOOK_EVENTS {
        uuid id PK
        varchar source
        varchar event_type
        boolean signature_valid
        varchar processing_status
        text payload
    }
```

Key constraints worth knowing: `UNIQUE (application_id, version_number)` on versions, `UNIQUE (provider, provider_deployment_id)` on deployments, `UNIQUE (application_id)` on `github_repositories` (one repo per app), and `ON DELETE CASCADE` from applications to all child tables.

### Domain enums

```mermaid
classDiagram
    class ApplicationStatus {
        <<enumeration>>
        DRAFT
        PUBLISHED
        ARCHIVED
    }
    class ApplicationType {
        <<enumeration>>
        ANDROID_APPLICATION
        WEB_APPLICATION
        DESKTOP_APPLICATION
        FULL_STACK_APPLICATION
        OTHER
    }
    class VersionStatus {
        <<enumeration>>
        DRAFT
        AVAILABLE
        PUBLISHED
        ARCHIVED
    }
    class AssetFileType {
        <<enumeration>>
        APK
        AAB
        EXE
        MSI
        ZIP
        DMG
        DEB
        APPIMAGE
        OTHER
    }
    class Platform {
        <<enumeration>>
        ANDROID
        WINDOWS
        MACOS
        LINUX
        WEB
        CROSS_PLATFORM
        OTHER
    }
    class StorageProvider {
        <<enumeration>>
        GITHUB_RELEASE
        EXTERNAL_URL
        S3
        GCS
        CLOUDFLARE_R2
        OTHER
    }
    class DeploymentProvider {
        <<enumeration>>
        VERCEL
        RENDER
        NETLIFY
        GITHUB_PAGES
        CLOUDFLARE_PAGES
        CUSTOM
        MANUAL
    }
    class DeploymentEnvironment {
        <<enumeration>>
        PRODUCTION
        PREVIEW
        STAGING
    }
    class AdminRole {
        <<enumeration>>
        ADMIN
        SUPER_ADMIN
    }
```

---

## 📡 API Reference

Interactive docs: **`/swagger-ui.html`** (OpenAPI JSON at `/v3/api-docs`). All JSON endpoints live under `/api/v1`.

### Public storefront (no authentication)

| Method | Path | Purpose |
|---|---|---|
| GET | `/public/platform` | Platform name and description |
| GET | `/public/categories` | List categories |
| GET | `/public/apps` | List/search published apps. Query: `q, category, platform, type, featured, page=0, size=20, sortBy=publishedAt, sortDir=desc` |
| GET | `/public/apps/featured` | Featured published apps |
| GET | `/public/apps/{slug}` | App detail |
| GET | `/public/apps/{slug}/screenshots` | Screenshots |
| GET | `/public/apps/{slug}/website` | Website / deployment info |
| GET | `/public/apps/{slug}/versions` | Published versions |
| GET | `/public/apps/{slug}/versions/latest` | Latest published version |
| GET | `/public/apps/{slug}/versions/{versionId}/release-notes` | Release notes |
| GET | `/public/apps/{slug}/assets` | Assets of the current version |
| GET | `/public/apps/{slug}/versions/{versionId}/assets` | Assets of a version |
| GET | `/public/apps/{slug}/deployments/latest` | Latest production deployment status |
| GET | `/public/assets/{assetId}/download` | Record download, 302 redirect (or JSON with `redirect=false`) |
| GET | `/public/apps/{slug}/versions/{versionId}/assets/{assetId}/download` | Scoped variant of the above |
| GET | `/public/assets/{assetId}/file` | Record download and **stream** the file |
| GET | `/public/apps/{slug}/versions/{versionId}/assets/{assetId}/file` | Scoped streaming variant |
| GET | `/public/apps/{slug}/updates` | Update info for one app. Query: `installedVersion`, `platform` |
| GET | `/public/updates` | Update info for all published apps. Query: `platform` |
| POST | `/public/updates/check` | Batch check, body `{ "apps": [{ "slug", "installedVersion" }] }` |
| GET | `/public/sitemap.xml` | XML sitemap |
| GET | `/`, `/health`, `/api/v1/health`, `/api/v1/public/health` | Lightweight health JSON (`GET` and `HEAD`) |

### Authentication

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/auth/login` | Public, rate-limited | Email + password → access and refresh token |
| POST | `/auth/refresh` | Public, rate-limited | Rotate refresh token |
| POST | `/auth/logout` | Public | Revoke the presented refresh token |
| GET | `/auth/me` | Admin | Current admin profile |

### Admin API (`Authorization: Bearer <accessToken>`)

| Resource | Endpoints |
|---|---|
| **Applications** `/admin/apps` | `GET` list · `POST` create · `GET /{id}` · `PUT /{id}` · `POST /{id}/publish` · `POST /{id}/unpublish` · `POST /{id}/archive` · `PATCH /{id}/featured` · `DELETE /{id}` |
| **Screenshots** `/admin/apps/{appId}/screenshots` | `GET` · `POST` · `PUT /{screenshotId}` · `DELETE /{screenshotId}` |
| **Categories** `/admin/categories` | `GET` · `POST` · `GET /{id}` · `PUT /{id}` · `DELETE /{id}` |
| **Dashboard** | `GET /admin/dashboard/stats` |
| **Versions** `/admin/apps/{appId}/versions` | `GET` · `POST` · `GET /{versionId}` · `PUT /{versionId}` · `POST /{versionId}/publish` · `POST /rollback` · `DELETE /{versionId}` |
| **Assets** `/admin/apps/{appId}/versions/{versionId}/assets` | `GET` · `POST` · `PUT /{assetId}` · `DELETE /{assetId}` |
| **GitHub** `/admin/apps/{appId}/github` | `GET` · `POST /connect` · `POST /sync` · `GET /commits` · `GET /releases` · `DELETE` |
| **Deployments** | `GET /admin/deployments` · `GET /admin/apps/{appId}/deployments` · `POST /admin/apps/{appId}/deployments` · `PATCH /admin/deployments/{deploymentId}/status` |
| **Downloads** | `GET /admin/downloads/stats` · `GET /admin/apps/{appId}/downloads/stats` |
| **Webhook audit** | `GET /admin/webhooks/events` |

### Webhook receivers

| Method | Path | Purpose |
|---|---|---|
| POST | `/integrations/webhooks/github` | GitHub `release` and `push` events |
| POST | `/integrations/webhooks/deployments/{provider}` | `vercel`, `render`, `netlify`, `custom` |

### Quick examples

```bash
# 1) Log in
curl -s -X POST "$API/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"<your-password>"}'

# 2) Browse the public catalogue
curl -s "$API/api/v1/public/apps?q=notes&platform=ANDROID&page=0&size=10"

# 3) Ask whether an update exists
curl -s "$API/api/v1/public/apps/my-app/updates?installedVersion=1.0.0&platform=ANDROID"

# 4) Publish an app as admin
curl -s -X POST "$API/api/v1/admin/apps/<app-id>/publish" \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

> Request-body field names for admin endpoints are defined by the DTO records in `src/main/java/.../*/dto`; check Swagger UI for the exact schema.

---

## 📊 Project Statistics and Data Charts

All figures below were measured from the repository source (`src/main/java`, `V1__init.sql`, controller annotations, `.env.example`). They describe the code at the time this README was written.

| Metric | Value |
|---|---|
| Main Java source files | **134** (1 bootstrap class + 11 packages) |
| Main Java lines | **8,930** |
| REST handler methods (`@Get/Post/Put/Patch/DeleteMapping`) | **70** (+ the health probe mapped on 4 paths) |
| Database tables | **13** (145 columns in total) |
| Flyway migrations | **3** |
| Test classes / `@Test` methods | **10** files / **18** methods |

### Endpoints by HTTP method

```mermaid
pie showData
    title REST handlers by HTTP method (70 total)
    "GET" : 38
    "POST" : 19
    "DELETE" : 6
    "PUT" : 5
    "PATCH" : 2
```

### Endpoints by access zone

```mermaid
pie showData
    title REST handlers by access zone (70 total)
    "Admin (Bearer JWT)" : 43
    "Public storefront" : 21
    "Auth" : 4
    "Webhook receivers" : 2
```

### REST handlers per module

```mermaid
xychart-beta
    title "REST handlers per module"
    x-axis ["application", "version", "asset", "download", "github", "deployment", "auth", "update", "webhook"]
    y-axis "Handlers" 0 --> 30
    bar [27, 10, 6, 6, 6, 5, 4, 3, 3]
```

### Source files per module

```mermaid
xychart-beta
    title "Java source files per module"
    x-axis ["application", "common", "auth", "deployment", "version", "asset", "github", "webhook", "download", "config", "update"]
    y-axis "Files" 0 --> 35
    bar [31, 18, 17, 15, 12, 10, 8, 8, 7, 4, 3]
```

### Lines of code per module

```mermaid
xychart-beta
    title "Java lines of code per module"
    x-axis ["application", "github", "deployment", "auth", "common", "version", "download", "webhook", "asset", "config", "update"]
    y-axis "Lines" 0 --> 2200
    bar [2029, 1104, 948, 907, 832, 776, 725, 514, 469, 366, 244]
```

### Columns per database table

```mermaid
xychart-beta
    title "Columns per table (V1__init.sql)"
    x-axis ["applications", "github_repos", "versions", "deployments", "assets", "webhook_events", "refresh_tokens", "admin_users", "categories", "screenshots", "downloads", "tags", "platforms"]
    y-axis "Columns" 0 --> 35
    bar [31, 18, 15, 13, 12, 11, 10, 9, 8, 7, 7, 2, 2]
```

### Rate-limit budgets (requests per 60 s window, defaults)

```mermaid
xychart-beta
    title "Default rate limits per client per 60 seconds"
    x-axis ["LOGIN / refresh", "DOWNLOAD", "WEBHOOK"]
    y-axis "Max requests" 0 --> 70
    bar [10, 30, 60]
```

### Token lifetimes (default configuration)

```mermaid
xychart-beta
    title "Token lifetime in minutes (log of use: short access, long refresh)"
    x-axis ["Access JWT (900 s)", "Refresh token (604,800 s)"]
    y-axis "Minutes" 0 --> 11000
    bar [15, 10080]
```

### Request-type distribution by exposure

```mermaid
flowchart LR
    classDef pub fill:#10B981,stroke:#047857,color:#fff
    classDef adm fill:#6366F1,stroke:#4338CA,color:#fff
    classDef sig fill:#F59E0B,stroke:#B45309,color:#111
    ALL["70 handlers"] --> PUB["21 public<br/>30%"]:::pub
    ALL --> ADM["43 admin<br/>61%"]:::adm
    ALL --> AU["4 auth<br/>6%"]:::pub
    ALL --> WH["2 webhooks<br/>3%"]:::sig
```

<details>
<summary><b>📋 Raw numbers behind the charts</b></summary>

| Module | Files | Lines | Handlers (GET/POST/PUT/PATCH/DELETE) |
|---|---:|---:|---|
| application | 31 | 2,029 | 27 (14/6/3/1/3) |
| github | 8 | 1,104 | 6 (3/2/0/0/1) |
| deployment | 15 | 948 | 5 (3/1/0/1/0) |
| auth | 17 | 907 | 4 (1/3/0/0/0) |
| common | 18 | 832 | 0 |
| version | 12 | 776 | 10 (5/3/1/0/1) |
| download | 7 | 725 | 6 (6/0/0/0/0) |
| webhook | 8 | 514 | 3 (1/2/0/0/0) |
| asset | 10 | 469 | 6 (3/1/1/0/1) |
| config | 4 | 366 | 0 |
| update | 3 | 244 | 3 (2/1/0/0/0) |
| *(root class)* | 1 | – | – |
| **Total** | **134** | **8,930** | **70** |

> The `application` module's 27 handlers include the public storefront, sitemap, admin apps, categories and dashboard controllers.

</details>

---

## 🚀 Getting Started

### Prerequisites

- Java 21 and Maven 3.9+ (or just Docker)
- PostgreSQL 16 (provided by Docker Compose)

### Option A: Docker Compose (recommended)

```mermaid
flowchart LR
    classDef s fill:#6366F1,stroke:#4338CA,color:#fff
    classDef d fill:#10B981,stroke:#047857,color:#fff
    E[".env file"]:::s --> DC["docker compose up --build"]:::s
    DC --> PG[("postgres:16-alpine<br/>volume pg_data, healthcheck pg_isready")]:::d
    PG -- "service_healthy" --> BE["backend container<br/>port 8080, non-root user"]:::s
    BE --> FW["Flyway migrates schema"]:::s --> BOOT["Seed admin if none exists"]:::s --> UP(["API ready<br/>/actuator/health"]):::d
```

```bash
git clone https://github.com/ashrithBalaji456/App_Store_Backend.git
cd App_Store_Backend

cp .env.example .env
# edit .env: set POSTGRES_PASSWORD, JWT_SECRET (32+ chars), ADMIN_EMAIL, ADMIN_PASSWORD

docker compose up --build
```

Then open:

- Health: <http://localhost:8080/actuator/health>
- Swagger UI: <http://localhost:8080/swagger-ui.html>

### Option B: Maven

Make sure PostgreSQL is running and reachable using the `DATABASE_*` values, then:

```bash
export SPRING_PROFILES_ACTIVE=dev
export JWT_SECRET="replace-with-at-least-32-character-secret-key"
export ADMIN_EMAIL="admin@example.com"
export ADMIN_PASSWORD="StrongPassword123!"
mvn spring-boot:run
```

### Startup sequence

```mermaid
sequenceDiagram
    autonumber
    participant JVM as Spring Boot
    participant ENV as DatabaseUrlEnvironmentPostProcessor
    participant FW as Flyway
    participant JPA as Hibernate (validate)
    participant BR as AdminBootstrapRunner

    JVM->>ENV: read DATABASE_URL
    ENV-->>JVM: convert postgresql://user:pass@host/db to JDBC form
    JVM->>FW: run V1, V2, V3 migrations
    FW-->>JVM: schema ready
    JVM->>JPA: validate entities against schema (ddl-auto = validate)
    JVM->>BR: ApplicationRunner
    alt no admin exists and ADMIN_SEED_ENABLED with email + password
        BR-->>JVM: seed initial administrator
    else no admin and credentials missing
        BR-->>JVM: log warning, skip bootstrap
    end
```

---

## ⚙️ Configuration Reference

Copy `.env.example` to `.env`. **Never commit real secrets.**

| Group | Variable | Default / example | Notes |
|---|---|---|---|
| Runtime | `SPRING_PROFILES_ACTIVE` | `dev` | `prod` on Render |
| | `PORT` | `8080` | |
| Branding | `APP_PLATFORM_NAME` | `Ashrith_Store` | Shown by `/public/platform` |
| | `APP_PLATFORM_DESCRIPTION` | `Personal Application Marketplace` | |
| | `APP_BASE_URL` | `http://localhost:5173` | Used in sitemap and metadata; set to your Vercel URL in production |
| | `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173,http://localhost:4173` | Comma-separated; wildcards such as `https://*.vercel.app` supported |
| Database | `DATABASE_URL` | `jdbc:postgresql://localhost:5432/appstore` | Also accepts `postgresql://user:pass@host:5432/db` |
| | `DATABASE_USERNAME`, `DATABASE_PASSWORD` | `appstore` | |
| | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_HOST_PORT` | `appstore`, `appstore`, *(required)*, `5432` | Docker Compose only |
| | `DB_POOL_MAX_SIZE`, `DB_POOL_MIN_IDLE` | 15 / 3 (10 / 2 in `prod` profile file) | HikariCP |
| JWT | `JWT_SECRET` | *(required, 32+ chars)* | |
| | `JWT_ISSUER` | `ashrith-labs-app-store` | |
| | `JWT_ACCESS_EXPIRATION_SECONDS` | `900` | 15 minutes |
| | `JWT_REFRESH_EXPIRATION_SECONDS` | `604800` | 7 days |
| Admin seed | `ADMIN_SEED_ENABLED` | `true` | Seeds only if no admin exists |
| | `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_DISPLAY_NAME` | – / – / `Ashrith Admin` | |
| URL safety | `ALLOW_HTTP_URLS` | `false` | Keep `false` in production |
| | `URL_VALIDATION_RESOLVE_DNS` | `true` | Blocks hosts that resolve to private IPs |
| GitHub | `GITHUB_API_BASE_URL`, `GITHUB_TOKEN`, `GITHUB_WEBHOOK_SECRET` | `https://api.github.com`, empty, empty | Token optional but raises API limits |
| | `GITHUB_SYNC_ENABLED`, `GITHUB_SYNC_CRON` | `false`, `0 */30 * * * *` | Scheduled sync fallback |
| | `GITHUB_CONNECT_TIMEOUT_MS`, `GITHUB_READ_TIMEOUT_MS`, `GITHUB_MAX_RETRIES` | `5000`, `10000`, `2` | |
| Deployment webhooks | `VERCEL_WEBHOOK_SECRET`, `RENDER_WEBHOOK_SECRET`, `NETLIFY_WEBHOOK_SECRET`, `CUSTOM_WEBHOOK_SECRET` | empty | An empty secret means that provider's signatures never validate |
| Rate limiting | `RATE_LIMIT_ENABLED` | `true` | |
| | `RATE_LIMIT_LOGIN_MAX` / `_WINDOW` | `10` / `60` | |
| | `RATE_LIMIT_DOWNLOAD_MAX` / `_WINDOW` | `30` / `60` | |
| | `RATE_LIMIT_WEBHOOK_MAX` / `_WINDOW` | `60` / `60` | |

### Pagination defaults

Default page size **20**, maximum **100** (`app.pagination`).

---

## ☁️ Deployment

```mermaid
flowchart LR
    classDef s fill:#6366F1,stroke:#4338CA,color:#fff
    classDef d fill:#10B981,stroke:#047857,color:#fff
    classDef e fill:#EC4899,stroke:#BE185D,color:#fff
    DEV["Push to GitHub"]:::e --> RND["Render Web Service<br/>builds the Dockerfile"]:::s
    subgraph IMG["Multi-stage Dockerfile"]
        B1["Stage 1: maven + JDK 21<br/>dependency:go-offline, package -DskipTests"]:::s --> B2["Stage 2: JRE 21 alpine<br/>non-root appuser, curl, HEALTHCHECK"]:::s
    end
    RND --> IMG --> RUN["java -XX:MaxRAMPercentage=75 -jar app.jar"]:::s
    DB[("Managed PostgreSQL<br/>DATABASE_URL")]:::d --> RUN
    RUN --> HC{"GET /actuator/health"}
    HC -- healthy --> LIVE(["Serving traffic"]):::d
    FE["Vercel frontend"]:::e -->|"CORS_ALLOWED_ORIGINS"| LIVE
    GH["GitHub / deploy hooks"]:::e -->|"signed webhooks"| LIVE
```

### Render checklist (from the project docs)

1. Create a **managed PostgreSQL** instance and copy its internal `DATABASE_URL`.
2. Create a **Web Service** from the repo using the included `Dockerfile`.
3. Set environment variables: `SPRING_PROFILES_ACTIVE=prod`, `DATABASE_URL`, `JWT_SECRET` (strong, 64+ chars), `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `APP_PLATFORM_NAME`, `APP_BASE_URL`, `CORS_ALLOWED_ORIGINS` (your Vercel URL), `ALLOW_HTTP_URLS=false`, `URL_VALIDATION_RESOLVE_DNS=true`.
4. Set the **health check path** to `/actuator/health`.
5. Flyway migrations run automatically on startup. After the first boot you may set `ADMIN_SEED_ENABLED=false`.

### Webhook setup

| Source | Payload URL | Secret variable | Events |
|---|---|---|---|
| GitHub | `https://<backend>/api/v1/integrations/webhooks/github` (content type `application/json`) | `GITHUB_WEBHOOK_SECRET` | Releases, Pushes |
| Vercel | `https://<backend>/api/v1/integrations/webhooks/deployments/vercel` | `VERCEL_WEBHOOK_SECRET` | Deployment events |
| Render | `https://<backend>/api/v1/integrations/webhooks/deployments/render` | `RENDER_WEBHOOK_SECRET` | Deploy events |
| Netlify | `https://<backend>/api/v1/integrations/webhooks/deployments/netlify` | `NETLIFY_WEBHOOK_SECRET` | Deploy events |
| Custom / GitHub Actions | `https://<backend>/api/v1/integrations/webhooks/deployments/custom` | `CUSTOM_WEBHOOK_SECRET` | Send `X-Webhook-Signature: sha256=<hmac>` |

---

## 🧪 Testing

```bash
mvn test
```

| Test class | Focus |
|---|---|
| `ValidationUnitTest` | Version and URL validation rules |
| `DownloadNamingUnitTest` | Branded download file naming |
| `DatabaseUrlEnvironmentPostProcessorTest` | Cloud `DATABASE_URL` → JDBC conversion |
| `AuthAndSecurityIntegrationTest` | Login, tokens, access rules |
| `ApplicationLifecycleIntegrationTest` | App create/publish lifecycle |
| `StorefrontExtrasIntegrationTest` | Public storefront extras |
| `GitHubIntegrationTest` | GitHub sync (OkHttp MockWebServer) |
| `DeploymentAndWebhookIntegrationTest` | Deployment webhooks |
| `PostgresTestcontainersIntegrationTest` | Real PostgreSQL via Testcontainers |

```mermaid
xychart-beta
    title "@Test methods per test class"
    x-axis ["ValidationUnit", "AuthSecurity", "DownloadNaming", "DbUrlPostProcessor", "AppLifecycle", "Storefront", "GitHub", "Deployment", "Postgres TC"]
    y-axis "Tests" 0 --> 5
    bar [4, 3, 3, 2, 2, 1, 1, 1, 1]
```

Integration tests extend `BaseIntegrationTest` and use `application-test.yml`; H2 is available for fast tests and Testcontainers for PostgreSQL parity (Docker must be running for the container-based test).

---

## 🚨 Error Model

Every error is returned as JSON by `GlobalExceptionHandler` (or the security entry points) in one shape:

```json
{
  "timestamp": "2026-12-10T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/admin/apps",
  "fieldErrors": [{ "field": "name", "message": "must not be blank" }]
}
```

| HTTP | `code` | Typical cause |
|---|---|---|
| 400 | `VALIDATION_ERROR`, `MALFORMED_REQUEST` | Bean validation failure, bad payload or parameter, restricted URL |
| 401 | `UNAUTHORIZED` | Missing/invalid token, bad credentials, invalid webhook signature |
| 403 | `FORBIDDEN` | Authenticated but lacking an admin role |
| 404 | `NOT_FOUND` | Unknown route, slug or id; unpublished content on public endpoints |
| 405 | `METHOD_NOT_ALLOWED` | Wrong HTTP method |
| 409 | `DATA_CONFLICT` and domain conflicts | Duplicate slug/version, published-version immutability, invalid state |
| 429 | `RATE_LIMIT_EXCEEDED` | Limit hit; see `Retry-After` |
| 500 | `INTERNAL_ERROR` | Unexpected failure (details are never leaked: stack traces and messages are disabled in `server.error`) |

> Domain exceptions (`DuplicateResourceException`, `InvalidStateException`, `ExternalIntegrationException`, and so on) extend `AppStoreException`; their exact HTTP status is set by each exception class, so confirm in `common/exception` when integrating.

---

## 🗂️ Project Structure

```text
App_Store_Backend/
├── Dockerfile                  # multi-stage build, non-root runtime, HEALTHCHECK
├── docker-compose.yml          # postgres:16-alpine + backend
├── .env.example                # all configurable variables
├── pom.xml                     # Spring Boot 3.4.3, Java 21
├── Code_Explanation.md         # plain-English walkthrough of the codebase
├── docs/ARCHITECTURE.md        # architecture and schema notes
└── src/
    ├── main/
    │   ├── java/com/ashrithlabs/appstore/
    │   │   ├── AppStoreApplication.java
    │   │   ├── config/         # AppProperties, CorsConfig, OpenApiConfig, DatabaseUrlEnvironmentPostProcessor
    │   │   ├── common/         # controller, dto, exception, model, ratelimit, validation
    │   │   ├── auth/           # controller, dto, entity, repository, security, service
    │   │   ├── application/    # controller, dto, entity, mapper, repository, service
    │   │   ├── version/        # controller, dto, entity, mapper, repository, service
    │   │   ├── asset/          # controller, dto, entity, mapper, repository, service
    │   │   ├── github/         # client, controller, dto, entity, repository, service
    │   │   ├── deployment/     # controller, dto, entity, mapper, provider, repository, service
    │   │   ├── update/         # controller, dto, service
    │   │   ├── download/       # controller, dto, entity, repository, service
    │   │   └── webhook/        # controller, entity, repository, security, service
    │   └── resources/
    │       ├── application.yml / application-dev.yml / application-prod.yml
    │       ├── logback-spring.xml
    │       ├── META-INF/spring.factories
    │       └── db/migration/   # V1__init.sql, V2__seed_default_categories.sql, V3__seed_marketplace_categories.sql
    └── test/                   # unit + integration tests, application-test.yml
```

---

## 👤 Author

**Ashrith Balaji** · GitHub: [@ashrithBalaji456](https://github.com/ashrithBalaji456)

| Project part | Repository |
|---|---|
| ⚙️ Backend (this repo) | [App_Store_Backend](https://github.com/ashrithBalaji456/App_Store_Backend) |
| 🎨 Frontend | [App_Store_frontend](https://github.com/ashrithBalaji456/App_Store_frontend) · [Live site](https://app-store-frontend-sigma.vercel.app/) |

<div align="center">

⭐ If this project helps you, consider starring the repository.

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:EC4899,50:8B5CF6,100:6366F1&height=140&section=footer&animation=fadeIn" width="100%" alt="footer"/>

</div>
