# Ashrith Labs Personal App Store — Backend Complete Simple-English Code Guide

Think of this guide as **two layers of clarity side-by-side** (formatted directly for GitHub with interactive Mermaid diagrams):
1. **Simple Everyday English:** Every single piece of code is explained like a real-life shop, security guard, filing cabinet, or doorbell — *zero coding jargon assumed*.
2. **Nothing Left Out:** All **134 Java files**, **59 Spring/Java annotations**, **38 Java keywords**, **19 Maven libraries**, **13 PostgreSQL tables**, and **GitHub Hooks** are included so you know what every single word in the codebase does.

---

## 0. First Principles in Simple English (Read This First!)

Imagine **Ashrith_Store** is a real-life **Digital App Shop**:

* **Frontend (React on Vercel)** = The **Store Showcase & Glass Window** visitors see on their phone or laptop.
* **Backend (Java + Spring Boot on Render)** = The **Back Office & Security Manager**. Visitors never walk inside it directly; the storefront asks it questions like *"Give me the list of apps"* or *"Stream this APK file"*.
* **Database (PostgreSQL on Neon)** = The **Permanent Filing Cabinet**. Even if the backend restarts or goes to sleep, every app, screenshot, version number, and download count stays safely saved here.
* **GitHub + GitHub Hooks (Webhooks)** = Your **Factory & Automatic Delivery Doorbell**. Instead of you logging into the Admin Panel every time you build a new `v1.0.1` APK on GitHub, GitHub automatically rings your backend's doorbell (`POST /api/v1/integrations/webhooks/github`) and hands over the new release details!

### Real-Life Translation Table (No Confusing Words!)

| Tech Term | Simple Everyday English |
| :--- | :--- |
| **API / Endpoint (`/api/v1/...`)** | A specific **service counter window** (e.g., `/public/apps` is the public catalog counter; `/admin/apps` is the VIP staff-only back door). |
| **Controller (`@RestController`)** | The **receptionist** sitting at each counter window taking orders (`GET`, `POST`, `PUT`, `DELETE`) and replying in clean JSON. |
| **DTO (`record`)** | A **printed order slip** with exact boxes (`name`, `email`, `password`). Prevents people from slipping random extra junk into your server. |
| **Service (`@Service`)** | The **store manager** who checks the rules (*"Is this app published? Is this email valid?"*) before touching the filing cabinet. |
| **Repository (`JpaRepository`)** | The **filing clerk** who walks to PostgreSQL to fetch, insert, or update rows safely. |
| **Entity (`@Entity`)** | A **blank index card template** matching one table in PostgreSQL (one card for an App, one for a Version, one for an APK link). |
| **JWT & Refresh Token** | A **15-minute visitor wristband** (`accessToken`) + a **7-day secret replacement ticket** (`refreshToken`). If someone tries to reuse a stolen old ticket, the guard locks out the whole login family! |
| **Flyway (`V1__init.sql`)** | The **carpenter** who runs once on startup and builds all 13 database drawers (`tables`) in the exact right order so nothing crashes. |
| **Webhook (`GitHub Hook`)** | An **automatic doorbell** from GitHub/Vercel/Render that tells your backend *"Hey! A new APK release (or website deploy) just finished!"* |

---

## 0.5 GitHub Hooks (Webhooks) Explained in Simple English

You asked specifically about **GitHub Hooks** — here is the complete picture of what you set up on GitHub and how the code handles it!

### What is a GitHub Webhook?
Normally, your App Store backend would have to **keep asking GitHub every 30 minutes**: *"Did Ashrith upload a new APK yet? No? Okay, ask again later..."* That wastes time.

A **GitHub Webhook** flips this around:
> Instead of your backend asking GitHub repeatedly, you give GitHub a **doorbell address (Payload URL)**:
> `https://app-store-backend-2r23.onrender.com/api/v1/integrations/webhooks/github`
> Whenever you click **Publish release** (e.g. `v1.0.1`) in a repo like `Task_Reminder_Frontend` or `Smart_Sleep-_Timer`, GitHub **immediately rings that doorbell** and sends a JSON package describing the new version and `.apk` download link!

### The 4 Parts You Configured on GitHub (And Why Each One Matters)
1. **Payload URL:** The exact backend door (`.../api/v1/integrations/webhooks/github`) that receives GitHub's message.
2. **Content type (`application/json`):** Tells GitHub to pack the message in clean JSON format instead of old URL-form text.
3. **Secret (`WEBHOOK_GITHUB_SECRET`):** A shared secret password saved in **two places**: inside GitHub's webhook box AND inside Render's `WEBHOOK_GITHUB_SECRET` environment variable.
   - GitHub mixes the message + secret together using math (`HMAC-SHA256`) and stamps the result in a header called `X-Hub-Signature-256`.
   - Your backend's **`WebhookSignatureVerifier`** does the exact same math using Render's secret.
   - **Why you saw `401` earlier, then `200` on redelivery:** When Render's secret didn't match yet (or wasn't saved), the guard rejected the doorbell with **`401 Unauthorized`** (*"Wrong secret stamp!"*). As soon as the secret matched and you clicked **Redeliver**, the guard checked `MessageDigest.isEqual(...)`, saw the stamps matched, and replied **`200 OK`**!
4. **Events (`Releases` checkbox):** Tells GitHub *"Only ring my doorbell when I create/publish a Release"* (so normal code edits don't spam fake app updates).

### Step-by-Step: What Happens Inside Backend When a GitHub Hook Arrives
1. **Step 1 — Security Gate (`RateLimitFilter`):** Allows up to 60 webhook calls per minute so bots can't flood your server.
2. **Step 2 — Raw Letter Reader (`WebhookController.receiveGitHubWebhook`):** Grabs the **exact raw bytes (`byte[] rawBody`)** from GitHub before touching anything else (changing even one space would break the security seal!).
3. **Step 3 — Seal Check (`WebhookSignatureVerifier.verifyGitHubSignature`):** Compares GitHub's `X-Hub-Signature-256` stamp against our `WEBHOOK_GITHUB_SECRET`. Fails safely with `401` if missing or wrong.
4. **Step 4 — Audit Diary (`WebhookService.handleGitHubWebhook`):** Saves the incoming webhook into the `webhook_events` table (`RECEIVED`) so even if something goes wrong, you have full proof in Admin Deployments/Webhook history.
5. **Step 5 — What GitHub Sent (`GitHubIntegrationService.processGitHubWebhook`):**
   - **If `X-GitHub-Event: ping`:** GitHub is just testing the doorbell ("Hello!"). Backend marks `webhook_configured = true` on that repo and replies `200 OK`.
   - **If `X-GitHub-Event: push`:** Backend updates the *latest commit SHA & commit message* on the connected repo **only** — it **never** pretends a source-code commit is a new Android `.apk`!
   - **If `X-GitHub-Event: release`:**
     1. Finds which App in your database owns `owner/repo_name` (e.g., `ashrithBalaji456/Task_Reminder_Frontend`).
     2. Strips `"v"` off `v1.0.3` -> `"1.0.3"`.
     3. Checks if `1.0.3` is already `PUBLISHED` — if yes, skips modifying it so a live published version is never silently overwritten!
     4. Reads every attached release file (like `app-debug.apk`), detects its type (`APK`, `AAB`, `EXE`, `ZIP`) and platform (`ANDROID`, `WINDOWS`), and attaches the asset link.
     5. Updates `latestAvailableVersion` on the app. If you turned ON `autoPublishReleases`, it publishes immediately to users + Updates tab; otherwise it saves as `AVAILABLE` waiting for your review!
6. **Safety Net (`GitHubScheduledSyncJob`):** If Render was sleeping or a webhook was missed, if `GITHUB_SYNC_ENABLED=true`, a timer checks connected repos every 30 minutes automatically.

*(Same exact webhook system also works for **Vercel, Render, Netlify, and Custom** website deployments via `/api/v1/integrations/webhooks/deployments/{provider}` — marking a website live ONLY when `environment == PRODUCTION` AND `status == SUCCESS`!)*

### Visual Diagram — How GitHub Hooks Work (`ping`, `push`, `release`, `401` vs `200`)

```mermaid
sequenceDiagram
    participant Dev as "Developer (GitHub Release)"
    participant GH as "GitHub Hookshot"
    participant RL as "RateLimitFilter (60/min)"
    participant WC as "WebhookController (raw byte[])"
    participant Ver as "WebhookSignatureVerifier"
    participant Svc as "WebhookService & GitHubService"
    participant DB as "Neon PostgreSQL"

    Dev->>GH: Click Publish Release v1.0.3 + app-debug.apk
    GH->>RL: POST /api/v1/integrations/webhooks/github
    RL->>WC: Forward untouched raw bytes + X-Hub-Signature-256
    WC->>Ver: Compute HmacSHA256(WEBHOOK_GITHUB_SECRET, rawBody)
    alt Secret missing or mismatch
        Ver-->>DB: Save webhook_events row (FAILED, signatureValid=false)
        Ver-->>GH: 401 Unauthorized (GitHub marks red warning!)
    else Secret stamp matches (MessageDigest.isEqual)
        Ver->>Svc: Save webhook_events row (RECEIVED)
        alt X-GitHub-Event == ping
            Svc->>DB: Mark webhook_configured = true
            Svc-->>GH: 200 OK (Green check on GitHub!)
        else X-GitHub-Event == push
            Svc->>DB: Save latestCommitSha only (never fake an APK release!)
            Svc-->>GH: 200 OK
        else X-GitHub-Event == release
            Svc->>DB: Strip "v", check if PUBLISHED (immutable!), attach APK/EXE/ZIP assets
            Svc-->>GH: 200 OK (Updates latestAvailableVersion or auto-publishes!)
        end
    end
```

---

### Full Backend 6-Layer Architecture Map

```mermaid
flowchart TB
    subgraph L1["Layer 1: Opening Doors, Config & Health"]
        A1["AppStoreApplication"]
        A2["DatabaseUrlEnvironmentPostProcessor"]
        A3["AppProperties & CorsConfig & OpenApiConfig"]
        A4["HealthController (/, /health, /actuator/health)"]
    end
    subgraph L2["Layer 2: Security Guards & Filters"]
        B1["RateLimitFilter (LOGIN 10/m, DOWNLOAD 30/m, WEBHOOK 60/m)"]
        B2["JwtAuthenticationFilter & JwtService (HMAC-256)"]
        B3["SecurityConfig (Public vs ROLE_ADMIN)"]
        B4["WebhookSignatureVerifier (GitHub / Vercel / Render)"]
    end
    subgraph L3["Layer 3: Front-Desk Receptionists (15 Controllers + @Valid)"]
        C1["PublicApplicationController & PublicAssetController"]
        C2["PublicDownloadController & PublicUpdateController"]
        C3["Admin*Controllers & AuthController & WebhookController"]
        C4["GlobalExceptionHandler (@RestControllerAdvice -> JSON errors)"]
    end
    subgraph L4["Layer 4: Store Managers & @Transactional Rules"]
        D1["ApplicationService & CategoryService & DashboardStatsService"]
        D2["VersionService & AssetService & UpdateDetectionService"]
        D3["AuthService (BCrypt + Token Family Reuse Revocation)"]
        D4["DownloadService & GitHubIntegrationService & DeploymentService & WebhookService"]
    end
    subgraph L5["Layer 5: Guarded External Helpers"]
        E1["UrlValidationService (SSRF LAN/localhost/metadata blocker)"]
        E2["AssetProxyStreamService (5-hop manual check + 32 KiB stream)"]
        E3["GitHubApiClient (5xx retries + rate-limit check)"]
        E4["Vercel / Render / Netlify / Custom Webhook Parsers"]
    end
    subgraph L6["Layer 6: Filing Cabinet (Flyway + JPA + Neon PostgreSQL)"]
        F1["Flyway V1__init.sql + V2 + V3 (13 Tables + 12 Categories)"]
        F2["11 JPA Repositories + ApplicationSpecifications"]
    end

    L1 --> L2 --> L3 --> L4 --> L5 --> L6
```

---

## Table of Contents

1. [How This Backend Works (Big Picture & Live Flows)](#1-how-this-backend-works-big-picture--live-flows)
2. [Project File & Package Map (134 Java Files + Resources + Tests)](#2-project-file--package-map)
3. [Complete Maven Artifacts (`pom.xml`) & Libraries Encyclopedia](#3-complete-maven-artifacts--libraries-encyclopedia)
4. [Zero-Knowledge Guide to Every Java Keyword Used Here](#4-zero-knowledge-guide-to-every-java-keyword-used-here)
5. [Complete Annotation Encyclopedia (Every Single `@Annotation`)](#5-complete-annotation-encyclopedia)
6. [Resources, Config Profiles, Flyway SQL Migrations (`V1`–`V3`) & Docker](#6-resources-config-profiles-flyway-sql--docker)
7. [File-by-File, Line-by-Line Code Walkthrough](#7-file-by-file-line-by-line-code-walkthrough)
   - [7.1 Root Application (`AppStoreApplication`)](#71-root-application)
   - [7.2 `config` Package (4 files)](#72-config-package)
   - [7.3 `common` Package (18 files)](#73-common-package)
   - [7.4 `auth` Package (17 files)](#74-auth-package)
   - [7.5 `application` Package (31 files)](#75-application-package)
   - [7.6 `asset` Package (10 files)](#76-asset-package)
   - [7.7 `version` Package (12 files)](#77-version-package)
   - [7.8 `download` Package (7 files)](#78-download-package)
   - [7.9 `update` Package (3 files)](#79-update-package)
   - [7.10 `github` Package (8 files)](#710-github-package)
   - [7.11 `deployment` Package (15 files)](#711-deployment-package)
   - [7.12 `webhook` Package (8 files)](#712-webhook-package)
8. [Automated Tests (`src/test/java` — 10 Test Suites)](#8-automated-tests)

---

## 1. How This Backend Works (Big Picture & Live Flows)

Think of this backend like a **secure automated warehouse + storefront receptionist**:
1. **Before it even opens its doors (Startup):**
   - `DatabaseUrlEnvironmentPostProcessor` reads cloud database links (like Render/Neon `postgresql://user:pass@host/db`) and converts them into the exact `jdbc:postgresql://...` format PostgreSQL drivers need.
   - **Flyway** inspects PostgreSQL and runs `V1__init.sql`, `V2__seed_default_categories.sql`, and `V3__seed_marketplace_categories.sql` to build 13 database tables and seed 12 app categories.
   - `AdminBootstrapRunner` creates the initial administrator account (hashing the password with **BCrypt** so the raw password is never stored).
2. **Whenever an HTTP request arrives (from React frontend, browser, curl, or GitHub webhook):**
   - First it passes through **CORS** (browser domain whitelist) and **`RateLimitFilter`** (blocks spam on login, downloads, and webhooks).
   - Next **`JwtAuthenticationFilter`** checks if the `Authorization: Bearer <token>` header carries a valid signed JWT.
   - Next **`SecurityConfig`** enforces route permissions (`/api/v1/public/**`, `/api/v1/auth/**`, `/api/v1/integrations/webhooks/**`, `/actuator/health`, `/swagger-ui.html` are public; `/api/v1/admin/**` requires `ADMIN` or `SUPER_ADMIN` role).
   - Finally the matching **`@RestController`** validates inputs (`@Valid`), calls a **`@Service`** (business logic + `@Transactional` database transactions), which talks to **`JpaRepository`** (SQL queries) or external APIs (`GitHubApiClient`, `AssetProxyStreamService`), and returns clean JSON DTOs (`record`s). Any error bubbles into **`GlobalExceptionHandler`**, which converts it into a consistent `ApiErrorResponse`.

### Flow A — Server Startup & Database Preparation

```mermaid
flowchart LR
    A["JVM runs AppStoreApplication.main()"] --> B["META-INF/spring.factories loads DatabaseUrlEnvironmentPostProcessor"]
    B --> C["Converts postgresql:// to jdbc:postgresql:// + extracts username/password"]
    C --> D["HikariCP connects to PostgreSQL / Neon"]
    D --> E["Flyway runs V1__init.sql + V2 + V3"]
    E --> F["Hibernate validates @Entity classes against tables"]
    F --> G["AdminBootstrapRunner seeds initial AdminUser with BCrypt"]
    G --> H["Tomcat listens on PORT 8080 + /actuator/health ready"]
```

### Flow B — Incoming HTTP Request Security Pipeline

```mermaid
sequenceDiagram
    participant Client as Browser / React / curl
    participant RL as RateLimitFilter
    participant JWT as JwtAuthenticationFilter
    participant SC as SecurityConfig Rules
    participant Ctrl as RestController + Valid
    participant Svc as Service + Transactional
    participant DB as PostgreSQL

    Client->>RL: HTTP Request (e.g. POST /api/v1/admin/apps)
    RL->>RL: Fixed-window check (LOGIN/DOWNLOAD/WEBHOOK)
    alt Limit exceeded
        RL-->>Client: 429 Too Many Requests + Retry-After
    else Allowed
        RL->>JWT: Forward request
        JWT->>JWT: Parse Authorization Bearer JWT via JJWT HMAC key
        JWT->>SC: Set SecurityContextHolder if valid
        SC->>SC: Public permitAll OR requires ROLE_ADMIN / ROLE_SUPER_ADMIN
        SC->>Ctrl: Invoke controller method & validate @RequestBody
        Ctrl->>Svc: Execute business rules inside DB transaction
        Svc->>DB: Run JPA / SQL queries
        DB-->>Ctrl: Return records / Entity data
        Ctrl-->>Client: 200 / 201 JSON (or GlobalExceptionHandler JSON error)
    end
```

### Flow C — Admin Login, JWT Access & Refresh Token Rotation (Reuse Detection)

```mermaid
sequenceDiagram
    participant Admin as Admin Dashboard
    participant AC as AuthController
    participant AS as AuthService
    participant DB as admin_users & refresh_tokens

    Admin->>AC: POST /api/v1/auth/login (email, password)
    AC->>AS: authenticate & compare BCrypt passwordHash
    AS->>DB: Store SHA-256 hash of random 48-byte refresh token (new familyId)
    AS-->>Admin: 200 OK (accessToken 15m JWT + raw refreshToken 7d + AdminProfile)

    Note over Admin,DB: Later, accessToken expires -> Frontend sends refreshToken
    Admin->>AC: POST /api/v1/auth/refresh
    AC->>AS: Lookup SHA-256(rawRefreshToken)
    alt Token valid & not revoked
        AS->>DB: Mark old token revoked, issue new child token in SAME familyId
        AS-->>Admin: New accessToken + new refreshToken
    else Old already-revoked token replayed (THEFT DETECTED!)
        AS->>DB: revokeAllByFamilyId(familyId) -- commits via noRollbackFor!
        AS-->>Admin: 401 Unauthorized (entire session family locked out)
    end
```

### Flow D — Branded File Streaming Download (`/file` vs `/download`)

```mermaid
flowchart TD
    U["User clicks Download APK in Ashrith_Store"] --> E["GET /api/v1/public/assets/{assetId}/file"]
    E --> DS["DownloadService.recordAndResolveDownload()"]
    DS --> SSRF1["UrlValidationService validates downloadUrl (blocks localhost/private IP/HTTP in prod)"]
    DS --> EV["Insert DownloadEvent row (no IP address) + increment download counters"]
    DS --> NAME["resolveDownloadFileName(): converts generic app-debug.apk -> smart-sleep-timer-v1.0.apk"]
    NAME --> APS["AssetProxyStreamService.streamAsset()"]
    APS --> RED["Follow up to 5 HTTP redirects manually via JDK HttpClient, SSRF-checking every hop!"]
    RED --> STR["Stream chunks (32,768 bytes at a time) directly to browser with Content-Disposition attachment"]
```

### Flow E — GitHub Release Webhook -> Automatic Version Sync

```mermaid
flowchart LR
    GH["GitHub sends POST /api/v1/integrations/webhooks/github"] --> WC["WebhookController reads raw byte[] body"]
    WC --> VER["WebhookSignatureVerifier verifies X-Hub-Signature-256 using HmacSHA256 + constant-time MessageDigest.isEqual"]
    VER --> LOG["WebhookService persists WebhookEvent audit row (RECEIVED -> PROCESSED/IGNORED/FAILED)"]
    LOG --> GIS["GitHubIntegrationService.processGitHubWebhook()"]
    GIS --> REL{"Event == release?"}
    REL -->|Yes| UPS["upsertVersionFromRelease(): strip leading v, validate version, skip if already PUBLISHED"]
    UPS --> ASS["Attach release assets + infer AssetFileType & Platform"]
    ASS --> AUTO{"autoPublishReleases == true?"}
    AUTO -->|Yes| PUB["Publish version + update Application.currentPublishedVersion & download flags"]
    AUTO -->|No| AVAIL["Save as DRAFT/AVAILABLE for admin review + update latestAvailableVersion"]
```

---

## 2. Project File & Package Map

This codebase uses a **package-by-feature modular monolith** layout inside `src/main/java/com/ashrithlabs/appstore`:

| Package | File Count | Responsibility |
| :--- | :---: | :--- |
| `(root)` | 1 | `AppStoreApplication.java` — Spring Boot entrypoint |
| `config` | 4 | YAML property binding (`@ConfigurationProperties`), CORS rules, Neon/Render `DATABASE_URL` translator, Swagger grouping |
| `common` | 18 | Health probe controller, global error JSON formatter, custom exceptions, fixed-window rate limiter, SSRF URL blocker, slug & version utilities, pagination |
| `auth` | 17 | Admin entity, refresh-token family storage, BCrypt seeding, JWT signing/parsing, Spring Security filter chain |
| `application` | 31 | Storefront apps, categories, screenshots, dynamic JPA search specs, admin dashboard stats, XML SEO sitemap |
| `asset` | 10 | Downloadable files (APK, AAB, EXE, MSI, ZIP, OTHER), storage providers, platform/type enums |
| `version` | 12 | Immutable release lifecycle (`DRAFT` / `AVAILABLE` / `PUBLISHED` / `ARCHIVED`), rollback cloning |
| `download` | 7 | Privacy-safe download event tracking, branded filename resolver, SSRF-safe reverse-proxy file streamer |
| `update` | 3 | Unified client version comparator + web production deployment snapshot checks |
| `github` | 8 | Resilient GitHub REST client (exponential retry), webhook processor, scheduled fallback cron sync |
| `deployment` | 15 | Deployment tracking (`PRODUCTION`/`PREVIEW`), strategy parsers for Vercel, Render, Netlify, and Custom webhooks |
| `webhook` | 8 | Incoming webhook receiver controller, HMAC signature verifier, audit log entity & admin event inspector |
| `src/main/resources` | 8 | `application*.yml` configs, Logback XML, `spring.factories`, Flyway SQL scripts (`V1`–`V3`) |
| `src/test/java` | 10 | Unit tests, `@SpringBootTest` MockMvc integration suites, and real PostgreSQL Testcontainers suite |

**Grand Totals verified on disk:** `134` main Java files + `8` resource files + `10` test Java files + `pom.xml` + `Dockerfile`.

---

## 3. Complete Maven Artifacts (`pom.xml`) & Libraries Encyclopedia

Think of **`pom.xml`** (Project Object Model) as the shopping list + recipe book that **Maven** uses to download compiled Java libraries (`.jar` files), compile Java 21 code, run Flyway/JUnit tests, and bundle everything into one runnable fat JAR (`app-store-backend-1.0.0.jar`).

### 3.1 Build Parent & Properties (`pom.xml`)

| Element | Coordinates / Value | What It Does |
| :--- | :--- | :--- |
| Parent POM | `org.springframework.boot:spring-boot-starter-parent:3.4.3` | Pins hundreds of compatible library versions (Spring Framework, Hibernate, Jackson, Tomcat, JUnit) so dependencies never clash. |
| Project ID | `com.ashrithlabs:app-store-backend:1.0.0` | Our unique Maven coordinates (`groupId:artifactId:version`). |
| Java Version | `<java.version>21</java.version>` | Enables Java 21 LTS features (immutable `record`s, `switch` expressions with `yield`, `HttpClient`, `HexFormat`). |
| JJWT Version | `<jjwt.version>0.12.6</jjwt.version>` | Version variable reused across all three `jjwt-*` artifacts. |
| SpringDoc Version | `<springdoc.version>2.8.5</springdoc.version>` | OpenAPI 3 / Swagger UI version compatible with Spring Boot 3.4. |

### 3.2 Production Dependencies (`dependencies` in `pom.xml`)

| Artifact (`groupId:artifactId`) | Scope | Plain-English Purpose | Libraries Exposed |
| :--- | :--- | :--- | :--- |
| `org.springframework.boot:spring-boot-starter-web` | compile | Turns the app into an HTTP REST API server using **embedded Apache Tomcat**, **Spring MVC** (`@RestController`), and **Jackson** (`ObjectMapper` converting Java objects <-> JSON). | Spring Web, Spring WebMVC, Tomcat, Jackson Databind |
| `org.springframework.boot:spring-boot-starter-security` | compile | Protects endpoints with a security filter chain, user principals, role authorization, and **BCrypt** password hashing. | Spring Security Core/Web/Config (`BCryptPasswordEncoder`) |
| `org.springframework.boot:spring-boot-starter-data-jpa` | compile | Connects Java `@Entity` objects to SQL tables automatically using **Hibernate ORM**, **HikariCP** connection pooling, and **Spring Data JPA** repositories. | Hibernate, Jakarta Persistence (`jakarta.persistence.*`), HikariCP, Spring Transactions (`@Transactional`) |
| `org.springframework.boot:spring-boot-starter-validation` | compile | Automatically checks rules like `@NotBlank`, `@Email`, `@Size`, `@Min`, `@Pattern` on incoming JSON payloads. | Jakarta Bean Validation (`jakarta.validation.*`), Hibernate Validator |
| `org.springframework.boot:spring-boot-starter-actuator` | compile | Adds production operational endpoints like `/actuator/health` (for Docker/Render readiness checks) and `/actuator/info`. | Spring Boot Actuator |
| `org.flywaydb:flyway-core` | compile | Version-controls SQL database changes (`V1__...`, `V2__...`, `V3__...`) so tables are created safely in exact order on startup. | Flyway migration engine |
| `org.flywaydb:flyway-database-postgresql` | compile | PostgreSQL-specific Flyway dialect adapter (required separately since Flyway 10+). | Flyway PostgreSQL support |
| `org.postgresql:postgresql` | `runtime` | Official PostgreSQL JDBC driver translating Java SQL calls over TCP/SSL to PostgreSQL or Neon DB. Marked `runtime` so code doesn't hardcode driver classes. | `org.postgresql.Driver` |
| `io.jsonwebtoken:jjwt-api` (`0.12.6`) | compile | Clean Java API for building and validating cryptographic JSON Web Tokens (`Jwts`, `Claims`, `JwtException`, `Keys`). | `io.jsonwebtoken.*` |
| `io.jsonwebtoken:jjwt-impl` (`0.12.6`) | `runtime` | Internal HMAC/signature cryptography implementation used automatically behind `jjwt-api`. | JJWT runtime engine |
| `io.jsonwebtoken:jjwt-jackson` (`0.12.6`) | `runtime` | Connects JJWT to Jackson so token claims serialize to/from JSON cleanly at runtime. | JJWT Jackson serializer |
| `org.springdoc:springdoc-openapi-starter-webmvc-ui` (`2.8.5`) | compile | Reads controllers, DTOs, `@Tag`, `@Operation`, `@Schema` and automatically builds `/v3/api-docs` + interactive **Swagger UI** at `/swagger-ui.html`. | SpringDoc + Swagger UI + Swagger v3 Annotations (`io.swagger.v3.*`) |

### 3.3 Test Dependencies (`scope=test` — never packaged into final production JAR)

| Artifact (`groupId:artifactId`) | Purpose |
| :--- | :--- |
| `org.springframework.boot:spring-boot-starter-test` | Bundles **JUnit 5** (test runner), **Mockito** (`@Mock`, fakes), **AssertJ** (`assertThat`), and **MockMvc** (simulated HTTP calls without opening a real port). |
| `org.springframework.security:spring-security-test` | Helpers for testing secured admin routes cleanly. |
| `org.springframework.boot:spring-boot-testcontainers` | Spring Boot `@ServiceConnection` wiring for ephemeral Docker databases during tests. |
| `org.testcontainers:junit-jupiter` | Starts & cleans up Docker containers around JUnit 5 tests automatically. |
| `org.testcontainers:postgresql` | Spins up a real PostgreSQL Docker container (`postgres:16-alpine`) for `PostgresTestcontainersIntegrationTest`. |
| `com.h2database:h2` | Fast in-memory SQL database (running in `MODE=PostgreSQL` inside `src/test/resources/application-test.yml`) for rapid integration tests even when Docker isn't used. |
| `com.squareup.okhttp3:mockwebserver:4.12.0` | Lightweight local HTTP fake server used in `GitHubIntegrationTest` to simulate GitHub REST API `200`, `403` rate-limits, `404`, and retry responses deterministically. |

### 3.4 Build Plugins (`build.plugins` in `pom.xml`)

| Plugin | Configuration & Purpose |
| :--- | :--- |
| `org.springframework.boot:spring-boot-maven-plugin` | Packages compiled classes + all runtime JARs into one self-contained executable fat JAR for `java -jar app.jar`. |
| `org.apache.maven.plugins:maven-compiler-plugin` | Sets `<parameters>true</parameters>` so parameter names like `@PathVariable UUID id` or `@RequestParam String slug` are preserved in `.class` bytecode (otherwise Spring needs explicit names like `@PathVariable("id")`). |

### 3.5 Standard JDK Libraries Imported Directly (`java.*`, `javax.*`, `jakarta.*`, `org.slf4j`)

Every single JDK and framework package imported across our 134 Java files:
- **`java.net.http.HttpClient` / `HttpRequest` / `HttpResponse`**: Built-in Java 11+ HTTP client used in `AssetProxyStreamService` to fetch remote APK/ZIP streams with manual hop-by-hop redirect checking.
- **`java.net.InetAddress`, `UnknownHostException`, `URI`, `URISyntaxException`, `URLDecoder`**: Used by `UrlValidationService` and `DatabaseUrlEnvironmentPostProcessor` for strict URI parsing and DNS resolution against SSRF attacks.
- **`javax.crypto.Mac`, `SecretKey`, `spec.SecretKeySpec`**: Used in `WebhookSignatureVerifier` for HMAC-SHA256 / HMAC-SHA1 verification of GitHub, Vercel, Render, Netlify, and Custom webhooks.
- **`java.security.MessageDigest`, `NoSuchAlgorithmException`, `SecureRandom`**: Used in `AuthService` (CSPRNG tokens + SHA-256 hashing), `RateLimitFilter` (IP anonymization hash), and `WebhookSignatureVerifier` (`MessageDigest.isEqual` prevents timing side-channel attacks).
- **`java.text.Normalizer` & `java.util.regex.*` (`Pattern`, `Matcher`)**: Unicode NFKD normalization in `SlugUtils` and regex matching in `VersionValidator`, `DownloadService`, `GitHubIntegrationService`.
- **`java.time.*` (`Instant`, `Duration`, `ZoneOffset`, `DateTimeFormatter`)**: All timestamps stored & emitted strictly in UTC (`Instant`).
- **`java.util.*`, `java.util.concurrent.*` (`ConcurrentHashMap`), `java.util.stream.*`, `java.util.function.*` (`Supplier`), `java.util.Base64`, `java.util.HexFormat`**: Collections, thread-safe rate-limit counters, functional streams, Base64/Hex decoding.
- **`java.io.InputStream`, `IOException` & `java.nio.charset.StandardCharsets`**: UTF-8 byte conversions and chunked binary streaming.
- **`jakarta.servlet.*` (`HttpServletRequest`, `HttpServletResponse`, `FilterChain`, `ServletException`)**: Low-level HTTP filter plumbing.
- **`org.slf4j.Logger`, `LoggerFactory`**: Structured logging facade writing to Logback (`logback-spring.xml`).

---

## 4. Zero-Knowledge Guide to Every Java Keyword Used Here

Below is **every single Java keyword** verified in `Backend/src/main/java` — if you understand this table, you can read any line of Java in this repository:

| Keyword | Plain-English Meaning | Real Example in This Repo |
| :--- | :--- | :--- |
| `package` | Folder address where the file lives so names don't collide. | `package com.ashrithlabs.appstore.auth.service;` |
| `import` | Pulls in a class/method from another package or library so you can use its short name. | `import org.springframework.stereotype.Service;` |
| `public` | Visible everywhere across the whole project. | `public class ApplicationService` |
| `private` | Locked inside the current class only (encapsulation — nobody outside can tamper with fields). | `private final ApplicationRepository applicationRepository;` |
| `protected` | Visible to the same package and subclasses (used when overriding Spring Security filters). | `protected void doFilterInternal(...)` |
| `class` | Blueprint defining data (fields) and behavior (methods) for objects or services. | `public class Application { ... }` |
| `record` | Modern Java immutable data carrier — automatically writes constructor, getters, `equals`, `hashCode`, `toString` in one line. Used for all DTOs! | `public record LoginRequest(String email, String password) {}` |
| `interface` | Contract listing methods *what* must be done without saying *how* (Spring Data implements interfaces automatically!). | `public interface ApplicationRepository extends JpaRepository<Application, UUID>` |
| `enum` | Fixed closed list of legal constants (prevents invalid typos like `"PUBLSIHED"`). | `public enum ApplicationStatus { DRAFT, PUBLISHED, ARCHIVED }` |
| `static` | Belongs to the class itself rather than a single object instance (constants, helper utilities, `main`). | `private static final int MAX_REDIRECTS = 5;` |
| `final` | "Lock this so it cannot change": on a field = assigned once in constructor; on a class = cannot be subclassed (e.g. `SlugUtils`). | `public final class SlugUtils` |
| `void` | Method returns no value (does an action, like `deleteApplication`). | `public void deleteApplication(UUID id)` |
| `extends` | Inherits fields/behavior from a parent class (`OncePerRequestFilter`, `RuntimeException`, `JpaRepository`). | `public class BadRequestException extends AppStoreException` |
| `implements` | Promises to fulfill every method in an `interface` (`UserDetails`, `DeploymentWebhookParser`, `ApplicationRunner`). | `public class AdminUserPrincipal implements UserDetails` |
| `new` | Creates a real object in memory from a class blueprint. | `new UnauthorizedException("Invalid credentials")` |
| `this` | Refers to the *current object instance* (used in constructors & setters to distinguish field vs parameter). | `this.applicationRepository = applicationRepository;` |
| `super` | Calls the parent class constructor/method (`RuntimeException` or `AppStoreException`). | `super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);` |
| `return` | Exits the method immediately and hands back the result. | `return ResponseEntity.ok(response);` |
| `if` / `else` | Decision branch (`true` path vs fallback path). | `if (app.getStatus() != ApplicationStatus.PUBLISHED) { ... }` |
| `switch` / `case` / `default` / `yield` | Clean multi-way branch; modern Java `switch` expressions return a value (`->` or `yield` for multi-statement arms). | `RateLimitFilter` policy switch; `DownloadService.resolveDownloadFileName` switch |
| `for` | Loops through each item in a list/array or counts hops (`MAX_REDIRECTS`). | `for (int hop = 0; hop <= MAX_REDIRECTS; hop++)` |
| `while` | Repeats as long as a condition stays true (reading stream chunks until `-1` EOF). | `while ((read = in.read(buffer)) != -1)` |
| `continue` | Skips the rest of the current loop iteration and moves to the next item. | `GitHubScheduledSyncJob` / loop skips |
| `try` / `catch` | Runs risky code (`try`), and handles failure gracefully (`catch`) without crashing the whole server. | `try { ... } catch (JwtException ex) { SecurityContextHolder.clearContext(); }` |
| `throw` / `throws` | Actively raises an error object (`throw`) or declares that a method can propagate a checked exception (`throws`). | `throw new DuplicateResourceException(...)` / `throws ServletException, IOException` |
| `boolean` / `byte` / `int` / `long` | Primitive value types: true/false (`boolean`), raw 8-bit data (`byte[]`), 32-bit integer (`int`), 64-bit integer (`long`). | `private long totalDownloads = 0L;` |
| `true` / `false` / `null` | Boolean literals (`true`/`false`) and "no object present" sentinel (`null`). | `return null;` / `private boolean revoked = false;` |

> **Plus 3 tiny Java symbols you'll see constantly:**
> - `<T>` (**Generics**): Type placeholder so containers stay type-safe (`ResponseEntity<AdminApplicationResponse>`, `Optional<Application>`, `List<AssetResponse>`).
> - `->` (**Lambda expression**): Inline anonymous function (`list.stream().map(a -> toResponse(a))`).
> - `::` (**Method reference**): Shortcut for a lambda calling one existing method (`assets.stream().map(assetMapper::toResponse)`).

---

## 5. Complete Annotation Encyclopedia (Every Single `@Annotation`)

Annotations starting with `@` attach metadata or automatic "superpowers" to classes, methods, fields, and parameters. Here is **every single annotation** used in `Backend/src/main/java` (zero omitted):

### 5.1 Spring Boot & Core Wiring (DI / Configuration / Scheduling)
| Annotation | Where Placed | Exact Effect |
| :--- | :--- | :--- |
| `@SpringBootApplication` | `AppStoreApplication` | Combines `@SpringBootConfiguration`, `@EnableAutoConfiguration`, and `@ComponentScan` — tells Spring to scan `com.ashrithlabs.appstore.*`, boot Tomcat, Hikari, Hibernate, Flyway, Security. |
| `@ConfigurationPropertiesScan` | `AppStoreApplication` | Automatically finds and binds `@ConfigurationProperties` classes (`AppProperties`). |
| `@EnableScheduling` | `AppStoreApplication` | Turns on Spring's background task scheduler so `@Scheduled` cron jobs run automatically. |
| `@ConfigurationProperties(prefix = "app")` | `AppProperties` | Maps every `app.*` setting in `application.yml` / environment variables into strongly-typed nested Java objects. |
| `@Configuration` | `SecurityConfig`, `CorsConfig`, `OpenApiConfig` | Marks a class as a source of Spring `@Bean` factory definitions. |
| `@Bean` | Methods in `@Configuration` classes | Registers the returned object (`SecurityFilterChain`, `PasswordEncoder`, `OpenAPI`, `CorsConfigurationSource`) in Spring's container for injection. |
| `@Component` | Mappers, filters, parsers, validators, jobs (`RateLimitFilter`, `JwtAuthenticationFilter`, `ApplicationMapper`, `GitHubApiClient`, `WebhookSignatureVerifier`, `AdminBootstrapRunner`, etc.) | Generic Spring-managed singleton bean. Spring auto-creates one instance and injects its constructor dependencies. |
| `@Service` | All service classes (`ApplicationService`, `AuthService`, `DownloadService`, `WebhookService`, etc.) | Semantic specialization of `@Component` for business-logic services. |
| `@PostConstruct` | `JwtService.init()` | Runs automatically right after Spring injects dependencies, before handling HTTP traffic (validates JWT secret is >= 32 UTF-8 bytes and creates HMAC `SecretKey`). |
| `@Scheduled(cron = "...")` | `GitHubScheduledSyncJob.syncEnabledRepositories()` | Runs the method on the configured cron schedule (default every 30 minutes). |
| `@Override` | Overridden interface/superclass methods | Compiler check guaranteeing the method signature truly matches the parent (`UserDetails`, `OncePerRequestFilter`, `DeploymentWebhookParser`). |
| `@NonNull` | `JwtAuthenticationFilter` & `RateLimitFilter` parameters | Spring nullability contract telling IDE/compiler `request`, `response`, `filterChain` will never be `null`. |

### 5.2 Spring Web / MVC & REST Controllers
| Annotation | Where Placed | Exact Effect |
| :--- | :--- | :--- |
| `@RestController` | All 15 controllers (`AuthController`, `PublicApplicationController`, `AdminApplicationController`, `HealthController`, etc.) | Combines `@Controller` + `@ResponseBody`: handles HTTP requests and serializes returned DTOs straight into JSON (or XML for `SitemapController`). |
| `@RestControllerAdvice` | `GlobalExceptionHandler` | Global interceptor catching exceptions thrown by *any* controller and translating them into clean `ApiErrorResponse` JSON. |
| `@ExceptionHandler(...)` | Methods in `GlobalExceptionHandler` | Routes specific exception classes (e.g. `AppStoreException`, `MethodArgumentNotValidException`) to specific HTTP status builders. |
| `@RequestMapping("/api/v1/...")` | Class level on controllers & `HealthController.health()` | Sets base URL path prefix (and optionally HTTP methods/paths like `{"/", "/health", "/actuator/health"}`). |
| `@GetMapping` / `@PostMapping` / `@PutMapping` / `@PatchMapping` / `@DeleteMapping` | Controller handler methods | Maps HTTP verbs `GET`, `POST`, `PUT`, `PATCH`, `DELETE` and optional sub-paths (`"/{id}"`, `"/{slug}/publish"`, etc.). |
| `@PathVariable` | Method parameters | Extracts dynamic segments from URL paths (`UUID id`, `String slug`). |
| `@RequestParam` | Method parameters | Extracts query string params (`?q=sleep&page=0&redirect=true`). |
| `@RequestHeader` | Method parameters | Extracts HTTP headers (`X-GitHub-Event`, `X-Hub-Signature-256`, `User-Agent`, `X-Anonymous-Session`). |
| `@RequestBody` | Method parameters | Deserializes JSON body into DTO (`CreateApplicationRequest`) — or raw `byte[]` in `WebhookController` so HMAC signature hashes the exact raw bytes! |
| `@AuthenticationPrincipal` | `AuthController.me(...)` | Injects the currently logged-in `AdminUserPrincipal` populated by `JwtAuthenticationFilter`. |

### 5.3 Jakarta Bean Validation (`jakarta.validation.*`)
| Annotation | Exact Validation Rule |
| :--- | :--- |
| `@Valid` | Placed next to `@RequestBody` on controllers; tells Spring to run all validation rules inside that DTO before the controller runs (else throws `MethodArgumentNotValidException` -> HTTP `400`). |
| `@NotBlank` | String must not be `null`, empty `""`, or whitespace `"   "`. |
| `@NotNull` | Field must not be `null` (used for enums, UUIDs, booleans). |
| `@Email` | Must follow valid email syntax (`LoginRequest.email`). |
| `@Size(min=..., max=...)` | Enforces character length bounds (`8..128` password, `150` name, `1024` URL, `2048` asset URL). |
| `@Min(value = 0)` | Numeric field must be `>= 0` (`AssetRequest.fileSize`). |
| `@Pattern(regexp = "...")` | String must match regex (slugs `^[a-z0-9]+(?:-[a-z0-9]+)*$`, SHA-256 64 hex chars `^[a-fA-F0-9]{64}$`). |

### 5.4 Spring Security Annotations
| Annotation | Where Placed | Exact Effect |
| :--- | :--- | :--- |
| `@EnableWebSecurity` | `SecurityConfig` | Activates custom Spring Security `SecurityFilterChain`. |
| `@EnableMethodSecurity` | `SecurityConfig` | Enables method-level security annotations like `@PreAuthorize` if added per method. |

### 5.5 JPA / Hibernate ORM & Database Transactions
| Annotation | Where Placed | Exact Effect |
| :--- | :--- | :--- |
| `@Entity` | Persistent model classes (`Application`, `AdminUser`, `RefreshToken`, `ApplicationCategory`, `ApplicationScreenshot`, `ApplicationVersion`, `ApplicationAsset`, `GitHubRepository`, `Deployment`, `DownloadEvent`, `WebhookEvent`) | Maps Java class to a PostgreSQL table. |
| `@Table(name = "...", uniqueConstraints = ...)` | Entity class level | Sets exact SQL table name (plus `@UniqueConstraint` on `application_versions` & `deployments`). |
| `@UniqueConstraint` | Inside `@Table` on `ApplicationVersion` & `Deployment` | Mirrors SQL uniqueness (`uq_app_version_number`, `uq_deployment_provider_ext_id`). |
| `@Id` | `UUID id` on every entity | Marks primary key column. |
| `@GeneratedValue(strategy = GenerationType.UUID)` | Alongside `@Id` | Hibernate generates a random v4 `UUID` automatically before insert. |
| `@Column(...)` | Entity fields | Maps column name (`snake_case`), `nullable`, `unique`, `length`, `updatable=false`, `columnDefinition="TEXT"`. |
| `@Enumerated(EnumType.STRING)` | Enum fields on entities | Stores enum name (`"PUBLISHED"`, `"ANDROID"`) instead of fragile numeric index (`0`, `1`). |
| `@ManyToOne(fetch = FetchType.LAZY, optional = ...)` | Foreign key fields | Many rows point to one parent row (`FetchType.LAZY` avoids loading parent unnecessarily). |
| `@OneToOne(fetch = FetchType.LAZY, optional = false)` | `GitHubRepository.application` | Exactly one GitHub repository connection per `Application`. |
| `@JoinColumn(name = "...")` | Alongside `@ManyToOne`/`@OneToOne` | Names the SQL foreign-key column (`application_id`, `version_id`, `category_id`, `admin_user_id`). |
| `@ElementCollection` & `@CollectionTable` | `Application.tags`, `Application.supportedPlatforms` | Stores simple value sets in side join tables (`application_tags`, `application_platforms`) without needing separate Entity classes. |
| `@PrePersist` | Entity lifecycle methods | Automatically sets `createdAt` (and `updatedAt` / `receivedAt` / `downloadedAt`) right before SQL `INSERT`. |
| `@PreUpdate` | Entity lifecycle methods | Automatically updates `updatedAt = Instant.now()` before every SQL `UPDATE`. |
| `@Transactional` | Service methods | Wraps DB writes in an all-or-nothing atomic SQL transaction (`readOnly = true` optimizes reads; `noRollbackFor = UnauthorizedException.class` in `AuthService.refresh` ensures security revocations still commit even when throwing HTTP 401!). |
| `@Query` | Repository methods | Explicit JPQL query (`JOIN FETCH` to prevent N+1 queries, aggregations like `SUM`, bulk updates). |
| `@Modifying` | Write `@Query` methods | Required by Spring Data JPA on `UPDATE`/`DELETE` JPQL statements (`incrementDownloadCount`, `revokeAllByFamilyId`). |
| `@Param("...")` | Parameters in `@Query` methods | Binds method argument to named `:param` placeholder in JPQL. |

### 5.6 Jackson JSON & OpenAPI / Swagger Annotations
| Annotation | Where Placed | Exact Effect |
| :--- | :--- | :--- |
| `@JsonIgnoreProperties(ignoreUnknown = true)` | `GitHubApiClient` response records | Tells Jackson not to crash if GitHub adds new JSON fields we didn't list. |
| `@JsonProperty("...")` | `GitHubApiClient` response records | Maps GitHub's `snake_case` keys (`full_name`, `html_url`, `default_branch`, `private`, `tag_name`, `published_at`, `browser_download_url`) to Java camelCase fields. |
| `@Tag` | Every controller | Groups endpoints into readable Swagger sections (`Public Storefront`, `Admin Applications`, `Authentication`, `Health`, `Integrations & Webhooks`, etc.). |
| `@Operation` | Controller methods | Adds endpoint summary & detailed documentation in `/swagger-ui.html`. |
| `@Schema` | DTO records & validation fields | Documents field descriptions and sample JSON values (`example = "1.0.0"`). |
| `@SecurityRequirement(name = "bearerAuth")` | Admin controllers & `AuthController.me` | Shows the Authorize lock icon in Swagger UI so admins can paste a Bearer JWT token to test endpoints. |

---

## 6. Resources, Config Profiles, Flyway SQL & Docker

### 6.1 `src/main/resources/META-INF/spring.factories` (1 line)
```properties
org.springframework.boot.env.EnvironmentPostProcessor=com.ashrithlabs.appstore.config.DatabaseUrlEnvironmentPostProcessor
```
Why this exists: Spring Boot loads `EnvironmentPostProcessor` plugins *before* creating any `@Bean` or reading datasource pools. Putting the class name here lets it convert Neon/Render `DATABASE_URL` early enough for HikariCP and Flyway to work seamlessly.

### 6.2 `src/main/resources/application.yml` (106 lines)
Controls every default and environment variable override (`${ENV_VAR:default}`):
- **`spring.application.name`**: `app-store-backend`
- **`spring.profiles.active`**: defaults to `dev` (`SPRING_PROFILES_ACTIVE`).
- **`spring.datasource`**: connects using `DB_URL` (`jdbc:postgresql://localhost:5432/ashrith_appstore`), `DB_USERNAME`, `DB_PASSWORD`, Hikari pool (`max=15`, `minIdle=3`, `connection-timeout=10000ms`).
- **`spring.jpa`**: `hibernate.ddl-auto: validate` (Hibernate never mutates schema blindly — Flyway owns migrations; Hibernate verifies entities match DB columns!), `open-in-view: false` (prevents lazy-loading leaks during JSON serialization), `jdbc.time_zone: UTC`.
- **`spring.flyway`**: `enabled: true`, `baseline-on-migrate: false`, `locations: classpath:db/migration`.
- **`spring.jackson`**: writes timestamps cleanly as ISO-8601 UTC strings (`write-dates-as-timestamps: false`).
- **`server.port`**: `${PORT:8080}`, `forward-headers-strategy: native` (respects `X-Forwarded-*` headers from Render/Vercel/reverse proxies).
- **`management`**: exposes Actuator `health`, `info`; `show-details: when_authorized`; `probes.enabled: true`.
- **`springdoc`**: API docs at `/v3/api-docs`, UI at `/swagger-ui.html`, sorted alphabetically.
- **`app.*`**: Binds `AppProperties` (`platform`, `cors`, `pagination`, `security.jwt`, `security.url-validation`, `admin`, `github`, `webhooks`, `rate-limit`).

### 6.3 `application-dev.yml` & `application-prod.yml`
- **`application-dev.yml`**: Enables `allow-http: true` and `resolve-dns: false` by default for local dev testing; turns on `DEBUG` logging for `com.ashrithlabs.appstore`.
- **`application-prod.yml`**: Locks `allow-http: false` (HTTPS-only external URLs) and `resolve-dns: true` (full DNS resolution SSRF block), sets Hikari pool defaults (`max=10`, `minIdle=2`), quiets security logs to `WARN`.

### 6.4 `logback-spring.xml` (16 lines)
Formats console logs with UTC ISO timestamps (`%d{yyyy-MM-dd'T'HH:mm:ss.SSSXXX}`), severity level, thread name, logger name, and message.

### 6.5 Flyway Migrations (`V1__init.sql`, `V2`, `V3`)
1. **`V1__init.sql` (226 lines)** — Creates **all 13 normalized PostgreSQL tables** (all `UUID` PKs, all timestamps `TIMESTAMP WITH TIME ZONE`):
   - `admin_users` (unique `email`, `password_hash`, `role`, `enabled`, `last_login_at`)
   - `refresh_tokens` (FK -> `admin_users` `ON DELETE CASCADE`, unique `token_hash`, `family_id`, `revoked`, `replaced_by_token_id`) + 3 indexes
   - `application_categories` (unique `name` & `slug`, `display_order`) + index
   - `applications` (nullable FK -> `application_categories` `ON DELETE SET NULL`, unique `slug`, cached snapshot columns for `current_published_version`, download flags, latest deployment snapshot, `total_downloads`) + 5 indexes
   - `application_tags` & `application_platforms` (composite PK + `ON DELETE CASCADE` to `applications`)
   - `application_screenshots` (FK -> `applications` `ON DELETE CASCADE`)
   - `application_versions` (FK -> `applications` `ON DELETE CASCADE`, `UNIQUE (application_id, version_number)` preventing duplicate version numbers) + 2 indexes
   - `application_assets` (FK -> `application_versions` `ON DELETE CASCADE`, `file_size`, `download_url`, `storage_provider`, `sha256_checksum`, `download_count`) + 2 indexes
   - `github_repositories` (`UNIQUE` FK -> `applications` 1-to-1 `ON DELETE CASCADE`, `sync_status`, `auto_publish_releases`, commit & release tracking) + index `(owner, repo_name)`
   - `deployments` (FK -> `applications` `ON DELETE CASCADE`, `UNIQUE (provider, provider_deployment_id)` making provider webhooks idempotent) + composite index
   - `download_events` (FKs -> `applications`, `application_versions`, `application_assets` with `ON DELETE CASCADE`; **zero IP address column** — privacy-safe!) + 4 indexes
   - `webhook_events` (nullable FK -> `applications` `ON DELETE SET NULL`, raw `payload`, `signature_valid`, `processing_status`) + 2 indexes
2. **`V2__seed_default_categories.sql` (8 lines)** — Inserts 5 fixed-UUID categories (`android-apps`, `web-apps`, `desktop-apps`, `full-stack-projects`, `developer-tools`).
3. **`V3__seed_marketplace_categories.sql` (28 lines)** — Idempotently inserts (`INSERT ... SELECT ... WHERE NOT EXISTS`) 7 more categories (`productivity`, `utilities`, `education`, `health-fitness`, `travel`, `entertainment`, `other`) compatible with both PostgreSQL and H2.

### 6.6 `Dockerfile` (25 lines)
Multi-stage container build:
1. **`builder` stage (`maven:3.9.9-eclipse-temurin-21-alpine`)**: Copies `pom.xml`, runs `mvn -B dependency:go-offline` (caches Maven JARs in a Docker layer), copies `src`, builds JAR via `mvn -B clean package -DskipTests`.
2. **`runtime` stage (`eclipse-temurin:21-jre-alpine`)**: Creates unprivileged `appuser:appgroup`, installs `curl` for `HEALTHCHECK`, copies built JAR, sets `-XX:MaxRAMPercentage=75.0` and starts `app.jar`.

---
## 7. File-by-File, Line-by-Line Code Walkthrough

Every file below lives under `src/main/java/com/ashrithlabs/appstore/`.

---

### 7.1 Root Application

#### 1. `AppStoreApplication.java` (16 lines)
- **Lines 8–10:** `@SpringBootApplication` boots component scanning & auto-configuration; `@ConfigurationPropertiesScan` binds `AppProperties`; `@EnableScheduling` turns on background cron scheduling (`GitHubScheduledSyncJob`).
- **Lines 11–15:** `public class AppStoreApplication` defines `public static void main(String[] args)`, calling `SpringApplication.run(AppStoreApplication.class, args)` to launch embedded Tomcat, Flyway migrations, Hibernate, and Spring Security.

---

### 7.2 `config` Package (4 Files)

#### 2. `config/AppProperties.java` (186 lines)
- **Lines 7–8:** `@ConfigurationProperties(prefix = "app")` binds every `app.*` block in `application.yml` into clean nested POJOs.
- **Lines 10–35:** Top-level mutable sub-objects + getters/setters: `platform`, `cors`, `pagination`, `security`, `admin`, `github`, `webhooks`, `rateLimit`.
- **Lines 36–185:** Eight `public static class` config groups:
  - `Platform` (L36–47): `name` (`"Ashrith Labs"`), `description`, `baseUrl` (`http://localhost:8080`).
  - `Cors` (L49–54): `allowedOrigins` list (`localhost:3000`, `localhost:5173`).
  - `Pagination` (L56–64): `defaultPageSize` (`20`), `maxPageSize` (`100`).
  - `Security` (L66–99): Nested `Jwt` (`secret`, `issuer`, `accessExpirationSeconds=900` = 15m, `refreshExpirationSeconds=604800` = 7d) and `UrlValidation` (`allowHttp=false`, `resolveDns=true`).
  - `Admin` (L102–116): `seedEnabled=true`, `email`, `password`, `displayName`.
  - `Github` (L118–144): `apiBaseUrl`, `token`, `webhookSecret`, `syncEnabled=false`, `syncCron="0 */30 * * * *"`, timeouts (`5000ms`/`10000ms`), `maxRetries=2`.
  - `Webhooks` (L146–160): `vercelSecret`, `renderSecret`, `netlifySecret`, `customSecret`.
  - `RateLimit` (L162–185): `enabled=true` plus max requests & windows (`login: 10/60s`, `download: 30/60s`, `webhook: 60/60s`).

#### 3. `config/CorsConfig.java` (37 lines)
- **Lines 11–15:** `@Configuration` registers `@Bean CorsConfigurationSource corsConfigurationSource(AppProperties)`.
- **Lines 16–36:** Configures browser cross-origin permissions: reads `appProperties.getCors().getAllowedOrigins()`, permits `GET, POST, PUT, PATCH, DELETE, OPTIONS`, headers (`Authorization`, `Content-Type`, `X-Anonymous-Session`), exposes `Content-Disposition` / `Retry-After` if needed, enables `allowCredentials(true)` for non-wildcard origins, applies across `/**`.

#### 4. `config/DatabaseUrlEnvironmentPostProcessor.java` (84 lines)
- **Lines 20–25:** `implements EnvironmentPostProcessor, Ordered`. Triggered *very early* via `META-INF/spring.factories` before datasource creation.
- **Lines 25–79:** Reads `DATABASE_URL` or `DB_URL`. If it starts with `postgresql://` or `postgres://`, parses `URI.create(...)`, rewrites scheme to `jdbc:postgresql://host[:port]/db?query`, decodes percent-encoded credentials with `URLDecoder` (only overriding `spring.datasource.username`/`password` if missing), handles missing `?sslmode=require` safely, and injects highest-priority `MapPropertySource`.
- **Lines 80–82:** `getOrder()` returns `Ordered.LOWEST_PRECEDENCE` so standard env properties load first and we normalize them right before Spring Boot binds `DataSourceProperties`.

#### 5. `config/OpenApiConfig.java` (59 lines)
- **Lines 11–26:** Registers `@Bean OpenAPI appStoreOpenApi(...)` configuring Swagger title/description from `AppProperties.Platform` plus HTTP `bearer` JWT security scheme named `"bearerAuth"`.
- **Lines 28–60:** Registers four `GroupedOpenApi` tabs in Swagger UI: `publicApi()` (`/api/v1/public/**`), `adminApi()` (`/api/v1/admin/**`), `authApi()` (`/api/v1/auth/**`), `integrationsApi()` (`/api/v1/integrations/**`).

---

### 7.3 `common` Package (18 Files)

#### 6. `common/controller/HealthController.java` (46 lines)
- **Lines 16–22:** `@RestController` injecting `AppProperties` for platform name.
- **Lines 26–38:** `@RequestMapping(value = {"/", "/health", "/actuator/health"}, method = {GET, HEAD})` returns `ResponseEntity.ok(new HealthStatusResponse("UP", platformName, Instant.now()))` so Render, UptimeRobot, and Docker probes always get instant `200 OK` JSON even on root `/`.
- **Lines 40–45:** `public record HealthStatusResponse(...)` immutable response structure.

#### 7–8. `common/dto/ApiErrorResponse.java` (29 lines) & `PageResponse.java` (29 lines)
- `ApiErrorResponse`: Standard error envelope (`timestamp`, `status`, `error`, `code`, `message`, `path`, `List<FieldErrorDetail> fieldErrors`) + nested `FieldErrorDetail(field, message)` record.
- `PageResponse<T>`: Generic paginated wrapper (`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`) with `<T> PageResponse<T> from(Page<T> springPage)` static converter.

#### 9–15. Exception Hierarchy (`common/exception/`)
- `AppStoreException.java` (29 lines): Base `RuntimeException` holding `HttpStatus status` and programmatic `String code`.
- `BadRequestException.java` (9 lines) -> `400 BAD_REQUEST` (`BAD_REQUEST`).
- `UnauthorizedException.java` (9 lines) -> `401 UNAUTHORIZED` (`UNAUTHORIZED`).
- `ResourceNotFoundException.java` (9 lines) -> `404 NOT_FOUND` (`RESOURCE_NOT_FOUND`).
- `DuplicateResourceException.java` (9 lines) -> `409 CONFLICT` (`DUPLICATE_RESOURCE`).
- `InvalidStateException.java` (9 lines) -> `409 CONFLICT` (`INVALID_STATE`).
- `ExternalIntegrationException.java` (13 lines) -> Dynamic upstream `HttpStatus` & error code (used by `GitHubApiClient` and `AssetProxyStreamService`).

#### 16. `common/exception/GlobalExceptionHandler.java` (115 lines)
- **Lines 25–28:** `@RestControllerAdvice` intercepts all exceptions across every controller.
- **Lines 30–96:** Separate `@ExceptionHandler` handlers:
  - `AppStoreException` -> preserves custom status + error code.
  - `MethodArgumentNotValidException` -> maps Bean Validation failures into `fieldErrors` list (`400`, `VALIDATION_ERROR`).
  - `ConstraintViolationException` -> parameter-level validation failures (`400`).
  - Malformed JSON/missing parameter/type mismatch -> `400`.
  - `DataIntegrityViolationException` -> DB unique/FK constraint errors (`409 CONFLICT`) without leaking raw SQL.
  - `AuthenticationException` -> `401`; `AccessDeniedException` -> `403`.
  - `HttpRequestMethodNotSupportedException` -> `405`; `NoResourceFoundException` -> `404`.
  - Catch-all `Exception.class` -> logs stack trace server-side (`log.error`) and returns generic `500 Internal Server Error` without exposing stack traces to clients.
- **Lines 97–113:** `buildResponse(...)` builds uniform `ResponseEntity<ApiErrorResponse>` with `Instant.now()` UTC timestamp.

#### 17. `common/model/Platform.java` (11 lines)
- Enum of supported target platforms: `ANDROID`, `WEB`, `WINDOWS`, `MACOS`, `LINUX`, `CROSS_PLATFORM`, `OTHER`.

#### 18–19. Rate Limiting (`common/ratelimit/RateLimitService.java` 84 lines & `RateLimitFilter.java` 102 lines)
- `RateLimitService`: Defines `enum Policy { LOGIN, DOWNLOAD, WEBHOOK }` and nested `WindowCounter` synchronized fixed-window tracker inside a `ConcurrentHashMap<String, WindowCounter>`. `tryConsume(policy, clientKey)` returns `RateLimitDecision(allowed, limit, remaining, retryAfterSeconds)` and resets counts when a window expires. Also cleans up stale entries cleanly and exposes `reset()` for tests.
- `RateLimitFilter extends OncePerRequestFilter`:
  - **Lines 33–72:** Resolves `Policy` from path (`POST .../auth/login` -> `LOGIN`; `.../download` or `.../file` -> `DOWNLOAD`; `.../webhooks/...` -> `WEBHOOK`). Skips all other routes.
  - **Lines 89–101 (`deriveEphemeralClientKey`):** Reads `X-Forwarded-For` / `X-Real-IP` / `remoteAddr`, hashes with **SHA-256** and takes first 16 hex chars in-memory (`MessageDigest`) so even memory keys don't retain raw user IPs. If over limit, responds `429 Too Many Requests` with `Retry-After` header and `ApiErrorResponse` JSON.

#### 20–23. Validation & Utilities (`common/validation/`)
- `PaginationUtils.java` (30 lines): Clamps `page >= 0`, clamps `size` between `1` and `appProperties.getPagination().getMaxPageSize()` (`100`), whitelists `sortBy` against allowed entity fields (preventing invalid JPQL sort injection!), builds `PageRequest`.
- `SlugUtils.java` (20 lines): Private constructor `final` helper. `slugify(input)` normalizes Unicode via `Normalizer.Form.NFKD` (strips accents), lowercases (`Locale.ROOT`), replaces non-alphanumeric runs with `-`, trims leading/trailing hyphens.
- `UrlValidationService.java` (146 lines): Critical **SSRF protection** guard:
  - `BLOCKED_HOSTNAMES` (L20–27): Blocks `"localhost"`, `"127.0.0.1"`, `"::1"`, `"0.0.0.0"`, `"metadata.google.internal"`, AWS/GCP metadata IP `"169.254.169.254"`.
  - `validateOptionalExternalUrl` (L35–40): Allows blank strings -> returns `null`, else validates.
  - `validateExternalUrl` (L42–87): Enforces `https` scheme (`http` allowed only if `app.security.url-validation.allow-http=true` in dev), forbids embedded credentials (`user:pass@host`), rejects empty/blocked hostnames and literal restricted IPs.
  - `validateResolvedAddresses` (L89–103) + `isDisallowedAddress` (L121–144): When `resolveDns=true`, runs `InetAddress.getAllByName(host)` and blocks loopback, site-local (`10.x`, `172.16-31.x`, `192.168.x`), link-local (`169.254.x.x`), multicast, any-local, IPv6 Unique Local (`fc00::/7`), and Carrier-Grade NAT (`100.64.0.0/10`)!
- `VersionValidator.java` (133 lines):
  - `validateAndNormalize(String)` (L22–32): Ensures non-blank string <= 100 chars matching `[A-Za-z0-9._+-]+` (allows both SemVer `1.0.0` and non-SemVer formats like `2026.12-beta`).
  - `isSemanticVersion(String)` (L34–43) & `isUpdateAvailable(installed, latest)` (L45–68): Strips optional leading `v`/`V`; if both parse as `major.minor.patch[-pre][+build]`, runs SemVer comparison (`compareNumericAndPrerelease` L70–94 & `comparePrerelease` L96–116 — a normal release beats pre-release like `1.0.0 > 1.0.0-rc.1`). Otherwise falls back safely to case-insensitive equality check (`!equalsIgnoreCase`).

---

### 7.4 `auth` Package (17 Files)

#### 24. `auth/controller/AuthController.java` (65 lines)
- `@RequestMapping("/api/v1/auth")`. Injects `AuthService`.
- **Lines 30–38 (`POST /login`):** Validates `LoginRequest`, forwards `User-Agent` header to `authService.login(...)`, returns `AuthResponse`.
- **Lines 40–48 (`POST /refresh`):** Validates `RefreshTokenRequest`, rotates token via `authService.refresh(...)`.
- **Lines 50–55 (`POST /logout`):** Revokes refresh token in DB, returns `204 No Content`.
- **Lines 57–64 (`GET /me`):** Protected route (`@SecurityRequirement`), receives `@AuthenticationPrincipal AdminUserPrincipal`, returns `AdminProfileResponse`.

#### 25–28. Auth DTOs (`auth/dto/`)
- `LoginRequest.java` (19 lines): Validated `email` (`@NotBlank @Email`) and `password` (`@NotBlank @Size(min=8, max=128)`).
- `RefreshTokenRequest.java` (10 lines): `@NotBlank String refreshToken`.
- `AuthResponse.java` (15 lines): `accessToken`, `refreshToken`, `tokenType` (`"Bearer"`), `expiresInSeconds`, `AdminProfileResponse admin`.
- `AdminProfileResponse.java` (17 lines): `UUID id`, `String email`, `String displayName`, `AdminRole role`, `Instant lastLoginAt` (never exposes `passwordHash`!).

#### 29–31. Auth Entities (`auth/entity/`)
- `AdminRole.java` (6 lines): `ADMIN`, `SUPER_ADMIN`.
- `AdminUser.java` (69 lines): `@Entity @Table(name = "admin_users")` storing `id` (UUID), unique `email`, `passwordHash` (BCrypt), `displayName`, `role`, `enabled`, `lastLoginAt`, `createdAt`, `updatedAt` with `@PrePersist`/`@PreUpdate`.
- `RefreshToken.java` (68 lines): `@Entity @Table(name = "refresh_tokens")` linking `@ManyToOne AdminUser`, storing SHA-256 `tokenHash` (64 hex chars, never plaintext!), `familyId` (tracks entire login lineage), `expiresAt`, `revoked`, `revokedAt`, `replacedByTokenId`, `userAgent`, `createdAt`.

#### 32–33. Auth Repositories (`auth/repository/`)
- `AdminUserRepository.java` (12 lines): `findByEmailIgnoreCase(String email)`, `existsByEmailIgnoreCase(String email)`.
- `RefreshTokenRepository.java` (25 lines): `findByTokenHashWithAdmin` (`JOIN FETCH rt.adminUser`), `revokeAllByFamilyId` (`@Modifying` bulk revocation on token reuse theft), `revokeAllByAdminUserId`.

#### 34–38. Security Plumbing (`auth/security/`)
- `AdminUserPrincipal.java` (59 lines): Adapts `AdminUser` to Spring Security's `UserDetails`, granting `SimpleGrantedAuthority("ROLE_" + role.name())`.
- `AdminUserDetailsService.java` (33 lines): Implements `UserDetailsService`; loads admin by email (case-insensitive) or UUID (`loadUserById`).
- `JwtService.java` (77 lines):
  - `@PostConstruct init()` (L28–41): Reads `app.security.jwt.secret`, verifies UTF-8 length >= 32 bytes (256-bit HMAC-SHA minimum), constructs `Keys.hmacShaKeyFor(...)`.
  - `generateAccessToken(AdminUser)` (L43–57): Signs compact JWT with `subject=admin.id`, `issuer`, claims `email`, `role`, `issuedAt`, `expiration`.
  - `parseAndValidateAccessToken(String)` (L63–75): Verifies signature + issuer (`requireIssuer(...)`) + expiry using `Jwts.parser().verifyWith(signingKey)`.
- `JwtAuthenticationFilter.java` (71 lines):
  - Runs once per HTTP request before `UsernamePasswordAuthenticationFilter`. Checks `Authorization: Bearer <token>`; if valid & account enabled, sets `UsernamePasswordAuthenticationToken` inside `SecurityContextHolder`; on invalid/expired JWT clears context silently so security rules decide `401` if protected.
- `SecurityConfig.java` (107 lines):
  - `@EnableWebSecurity @EnableMethodSecurity`.
  - Disables CSRF (`SessionCreationPolicy.STATELESS` REST API), attaches `CorsConfigurationSource`.
  - Configures custom `401 Unauthorized` & `403 Forbidden` JSON error writers returning `ApiErrorResponse`.
  - Public permits: `/`, `/health`, `/actuator/health`, `/actuator/info`, `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/api/v1/public/**`, `/api/v1/auth/login|refresh|logout`, `/api/v1/integrations/webhooks/**`.
  - Protected: `/api/v1/admin/**` requires `hasAnyRole("ADMIN", "SUPER_ADMIN")`. Any other route requires `.authenticated()`.
  - Orders `RateLimitFilter` before `JwtAuthenticationFilter`, which runs before `UsernamePasswordAuthenticationFilter`.
  - Defines `@Bean PasswordEncoder` -> `new BCryptPasswordEncoder(12)` (strength 12 rounds!) and `AuthenticationManager`.

#### 39–40. Auth Services (`auth/service/`)
- `AdminBootstrapRunner.java` (60 lines): Runs automatically once after startup (`ApplicationRunner`). If `seedEnabled=true`, email/password configured, and zero admins exist (`adminUserRepository.count() == 0`), creates initial `SUPER_ADMIN` user with BCrypt-hashed password (never logs the raw password!).
- `AuthService.java` (194 lines):
  - `login` (L55–80): Normalizes email lowercase, checks `passwordEncoder.matches` and `isEnabled()`, updates `lastLoginAt`, generates access JWT + 48-byte `SecureRandom` refresh token stored as SHA-256 hash (`hashToken` L167–175) under a new `familyId`.
  - `refresh` (L82–128): Annotated `@Transactional(noRollbackFor = UnauthorizedException.class)`! Hashes raw token, looks up in DB. **Security highlight:** if `existing.isRevoked()` is already `true` (replay attack!), it immediately revokes every token sharing `existing.getFamilyId()` and throws `401 Unauthorized` — because of `noRollbackFor`, that security revocation commits to PostgreSQL! Otherwise marks old token `revoked`, mints rotated child token (`same familyId`), saves `replacedByTokenId`, returns fresh pair.
  - `logout` (L130–143): Hashes token and revokes it idempotently.
  - `getProfile` (L145–150): Fetches admin profile by UUID.

---
### 7.5 `application` Package (31 Files)

#### 41–45. Controllers (`application/controller/`)
1. `AdminApplicationController.java` (136 lines): Base `/api/v1/admin/apps` (`@SecurityRequirement`):
   - `GET ""` (L32–49): Search/filter *all* statuses (`q`, `category`, `platform`, `type`, `status`, `featured`, pagination + sort).
   - `POST ""` (L50–54): Create app (`201 Created`).
   - `GET "/{id}"` (L56–60), `PUT "/{id}"` (L62–69), `DELETE "/{id}"` (L98–103 `204 No Content`).
   - Lifecycle transitions: `POST "/{id}/publish"` (L71–75), `POST "/{id}/unpublish"` (L77–81), `POST "/{id}/archive"` (L83–87), `PATCH "/{id}/featured"` (L89–96).
   - Screenshots: `GET`, `POST`, `PUT`, `DELETE` under `/{appId}/screenshots` (L105–135).
2. `AdminCategoryController.java` (59 lines): Base `/api/v1/admin/categories` — CRUD (`GET`, `POST`, `GET /{id}`, `PUT /{id}`, `DELETE /{id}`).
3. `AdminDashboardController.java` (30 lines): `GET /api/v1/admin/dashboard/stats` -> returns real DB counts via `DashboardStatsService`.
4. `PublicApplicationController.java` (102 lines): Base `/api/v1/public`:
   - `GET /platform` (L37–44): Configurable platform name/description/baseUrl.
   - `GET /categories` (L46–50): Ordered categories with published app counts.
   - `GET /apps` (L52–67): Search & filter **published** apps only.
   - `GET /apps/featured` (L69–73): Featured published apps sorted cleanly.
   - `GET /apps/{slug}` (L75–79): Public app details + ordered screenshots.
   - `GET /apps/{slug}/screenshots` (L81–85): Screenshots only.
   - `GET /apps/{slug}/website` (L87–100): Returns `productionWebsiteUrl` + live deployment snapshot (`lastDeploymentUrl`, `lastDeployedCommitSha`, `lastDeployedAt`, `lastDeploymentStatus`).
5. `SitemapController.java` (76 lines): `GET /api/v1/public/sitemap.xml` (`produces = MediaType.APPLICATION_XML_VALUE`) builds dynamic XML SEO sitemap containing `/`, `/explore`, `/updates`, `/library`, and every `PUBLISHED` app `/apps/{slug}` with `escapeXml(...)` sanitization and UTC `ISO_DATE`.

#### 46–58. Application DTO Records (`application/dto/` — 13 files)
- `CreateApplicationRequest` (66 lines) & `UpdateApplicationRequest` (62 lines): Validate `name` (`@NotBlank @Size(max=150)`), optional `slug` (`@Pattern` kebab-case), `shortDescription`, `detailedDescription`, `iconUrl`, `categoryId`, `tags`, `supportedPlatforms`, `applicationType` (`@NotNull`), `featured`, `featuredOrder`, `githubRepositoryUrl`, `githubOwner`, `githubRepoName`, `productionWebsiteUrl`.
- `AdminApplicationResponse` (49 lines): Full internal + storefront view including `github*`, `status`, timestamps, download flags, deployment snapshot, `screenshots`.
- `PublicApplicationSummaryResponse` (34 lines): Card-level public fields (no secrets/internal draft flags).
- `PublicApplicationDetailResponse` (41 lines): Full public app page payload including ordered screenshots, tags, platforms, published version info, and latest deployment snapshot.
- `CategoryRequest` (25 lines) & `CategoryResponse` (19 lines).
- `ScreenshotRequest` (20 lines) & `ScreenshotResponse` (18 lines).
- `FeaturedUpdateRequest` (9 lines): `boolean featured`, `Integer featuredOrder`.
- `PlatformInfoResponse` (9 lines): Platform name, description, baseUrl.
- `WebsiteInfoResponse` (18 lines): Live URL & production deployment fields.
- `DashboardStatsResponse` (16 lines): `totalApplications`, `publishedApplications`, `draftApplications`, `archivedApplications`, `totalVersions`, `totalAssets`, `totalCategories`, `totalDownloads`, `successfulDeployments`, `failedDeployments`.

#### 59–63. Entities & Enums (`application/entity/` — 5 files)
- `ApplicationStatus.java` (7 lines): `DRAFT`, `PUBLISHED`, `ARCHIVED`.
- `ApplicationType.java` (9 lines): `ANDROID`, `WEB`, `DESKTOP`, `FULL_STACK`, `OTHER`.
- `ApplicationCategory.java` (63 lines): `@Table(name = "application_categories")` — `id`, unique `name` & `slug`, `description`, `iconName`, `displayOrder`, `createdAt`, `updatedAt`.
- `Application.java` (199 lines): `@Table(name = "applications")` — core aggregate entity holding metadata, `@ManyToOne ApplicationCategory`, `@ElementCollection tags` (`application_tags`) & `supportedPlatforms` (`application_platforms`), download availability booleans, cached published version refs, GitHub coords, deployment snapshot (`lastSuccessfulDeploymentId`, `lastDeployedCommitSha`, `lastDeployedAt`, `lastDeploymentUrl`, `lastDeploymentStatus`), `totalDownloads`, UTC timestamps (`@PrePersist`/`@PreUpdate`).
- `ApplicationScreenshot.java` (55 lines): `@Table(name = "application_screenshots")` — `@ManyToOne Application`, `imageUrl`, `caption`, optional `Platform`, `displayOrder`, `createdAt`.

#### 64. Mapper (`application/mapper/ApplicationMapper.java` — 152 lines)
- `@Component` cleanly separating persistence entities from public/admin JSON contracts: copies collections safely, maps categories (`null`-safe), sorts tags/platforms consistently (`TreeSet`), converts screenshots, hides draft/private metadata from public summary/detail DTOs.

#### 65–68. Repositories & JPA Specifications (`application/repository/` — 4 files)
- `ApplicationCategoryRepository.java` (17 lines): `findAllByOrderByDisplayOrderAscNameAsc()`, `existsBySlug`, `existsByNameIgnoreCase`, `findBySlug`.
- `ApplicationScreenshotRepository.java` (13 lines): `findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc`, `deleteByApplicationId`.
- `ApplicationRepository.java` (33 lines): Extends `JpaRepository` + `JpaSpecificationExecutor<Application>`; custom `@Query sumTotalDownloads()` and atomic `@Modifying incrementTotalDownloads(@Param("id") UUID id)` (prevents lost-update race conditions when concurrent downloads happen!).
- `ApplicationSpecifications.java` (67 lines): Builds composable **JPA Criteria API** predicates (`filter(...)`) dynamically:
  - Case-insensitive `LOWER(name)` / `LOWER(shortDescription)` substring search (`q`) — parameterized, zero SQL injection.
  - Category slug join, `platform` membership (`criteriaBuilder.isMember(platform, root.get("supportedPlatforms"))`), `applicationType`, `status`, `featured`, adding `distinct(true)`.

#### 69–71. Services (`application/service/` — 3 files)
- `CategoryService.java` (127 lines): CRUD for categories + enforces unique name & auto-slugifies via `SlugUtils` if omitted; attaches live published counts per category.
- `DashboardStatsService.java` (50 lines): Aggregates real repository counts inside `@Transactional(readOnly = true)`.
- `ApplicationService.java` (448 lines):
  - `ALLOWED_SORT_FIELDS` (L33–35): Strict whitelist (`name`, `createdAt`, `updatedAt`, `publishedAt`, `totalDownloads`, `featuredOrder`).
  - Public queries always force `ApplicationStatus.PUBLISHED`; `findPublishedBySlug` rejects non-published apps with `404 ResourceNotFoundException` so drafts never leak!
  - `publishApplication` (L213–223) sets `PUBLISHED` & timestamps `publishedAt` if null; `unpublishApplication` -> `DRAFT`; `archiveApplication` -> `ARCHIVED` and clears `featured=false`.
  - `applyFields` (L341–404): Validates `iconUrl`, `githubRepositoryUrl`, `productionWebsiteUrl` through `UrlValidationService` (SSRF check!), resolves category, trims tags/platforms, auto-extracts `githubOwner` + `githubRepoName` from GitHub URL (`parseGitHubOwnerAndRepo` L416–440).
  - `refreshDownloadAvailabilityFromVersion` (L307–329): Inspects published version's assets and atomically sets `androidDownloadAvailable`, `windowsDownloadAvailable`, and `otherDownloadAvailable` flags!

---

### 7.6 `asset` Package (10 Files)

#### 72–73. Controllers (`asset/controller/`)
- `AdminAssetController.java` (66 lines): `/api/v1/admin/apps/{appId}/versions/{versionId}/assets` — `GET`, `POST`, `PUT /{assetId}`, `DELETE /{assetId}`.
- `PublicAssetController.java` (43 lines): `/api/v1/public/apps/{slug}` — `GET /assets` (current published version's assets, optional `?platform=`) & `GET /versions/{versionId}/assets` (specific published version's assets).

#### 74–75. Asset DTOs (`asset/dto/`)
- `AssetRequest.java` (37 lines): Validates `fileName` (`@NotBlank`), `fileType` (`@NotNull`), `platform` (`@NotNull`), `fileSize` (`@Min(0)`), `downloadUrl` (`@NotBlank @Size(max=2048)`), optional `storageProvider`, optional `sha256Checksum` (`@Pattern` exact 64 hex digits).
- `AssetResponse.java` (25 lines): `id`, `versionId`, `fileName`, `fileType`, `platform`, `fileSize`, `downloadUrl`, `storageProvider`, `sha256Checksum`, `downloadCount`, `createdAt`, `updatedAt`.

#### 76–78. Entities & Enums (`asset/entity/`)
- `AssetFileType.java` (13 lines): `APK`, `AAB`, `EXE`, `MSI`, `ZIP`, `DMG`, `APPIMAGE`, `DEB`, `TAR_GZ`, `OTHER`.
- `StorageProvider.java` (10 lines): `GITHUB_RELEASE`, `EXTERNAL_URL`, `S3`, `GCS`, `CLOUDFLARE_R2`, `OTHER`.
- `ApplicationAsset.java` (89 lines): `@Table(name = "application_assets")` linking `@ManyToOne ApplicationVersion`, stores metadata & `downloadCount` (`0L`), *never* stores large binary blobs directly inside PostgreSQL!

#### 79–81. Mapper, Repository & Service
- `AssetMapper.java` (26 lines): Converts `ApplicationAsset` -> `AssetResponse`.
- `ApplicationAssetRepository.java` (27 lines): Ordered asset lookups, `findByIdWithVersionAndApp` (`JOIN FETCH` version & application for single-query downloads), and `@Modifying incrementDownloadCount(UUID id)`.
- `AssetService.java` (133 lines): Enforces **immutability rule**: assets can *only* be added, edited, or deleted while their parent version is *not* `PUBLISHED` (throws `InvalidStateException` 409 otherwise!), validates every `downloadUrl` via `UrlValidationService`, and uppercases/normalizes checksums cleanly.

---

### 7.7 `version` Package (12 Files)

#### 82–83. Controllers (`version/controller/`)
- `AdminVersionController.java` (83 lines): `/api/v1/admin/apps/{appId}/versions` — `GET`, `POST`, `GET /{versionId}`, `PUT /{versionId}`, `POST /{versionId}/publish`, `POST /rollback`, `DELETE /{versionId}`.
- `PublicVersionController.java` (45 lines): `/api/v1/public/apps/{slug}/versions` — `GET` (published version history), `GET /latest` (latest published version), `GET /{versionId}/release-notes`.

#### 84–88. Version DTOs (`version/dto/` — 5 files)
- `CreateVersionRequest.java` (35 lines): `versionNumber`, optional `releaseName`, `releaseNotes`, `releaseDate`, `minimumSupportedVersion`, `githubReleaseUrl`, `githubReleaseTag`.
- `UpdateVersionRequest.java` (28 lines): Editable fields for unpublished versions.
- `RollbackRequest.java` (24 lines): `targetVersionId` + optional `newVersionNumber` & `releaseNotes` (supports two rollback modes!).
- `VersionResponse.java` (29 lines): Full version metadata + nested `List<AssetResponse> assets`.
- `ReleaseNotesResponse.java` (16 lines): Lightweight endpoint payload (`versionId`, `versionNumber`, `releaseName`, `releaseNotes`, `publishedAt`).

#### 89–93. Entity, Enum, Mapper, Repository & Service
- `VersionStatus.java` (8 lines): `DRAFT`, `AVAILABLE`, `PUBLISHED`, `ARCHIVED`.
- `ApplicationVersion.java` (104 lines): `@Table(name = "application_versions", uniqueConstraints = uq_app_version_number)` — `versionNumber`, `releaseName`, `releaseNotes`, `releaseDate`, `minimumSupportedVersion`, `status`, `githubReleaseId`, `githubReleaseUrl`, `githubReleaseTag`, `sourceVersionId` (audit link for cloned rollbacks!), UTC timestamps.
- `VersionMapper.java` (57 lines): Maps `ApplicationVersion` + asset list into `VersionResponse` & `ReleaseNotesResponse`.
- `ApplicationVersionRepository.java` (19 lines): Queries by `applicationId`, status ordering (`publishedAt DESC`), duplicate version checks (`existsByApplicationIdAndVersionNumberIgnoreCase`).
- `VersionService.java` (328 lines):
  - **Immutability protection (`updateVersion` L136–186 & `deleteVersion` L254–268):** Refuses silent overwrite or deletion once a version reaches `PUBLISHED`.
  - **Creation (`createVersion` L95–134):** Normalizes version number via `VersionValidator`, checks uniqueness, sets `Application.latestAvailableVersion`.
  - **Publishing (`publishVersion` L188–196 -> `publishVersionInternal` L288–312):** Sets version `PUBLISHED`, sets `publishedAt` / `releaseDate`, updates `Application.currentPublishedVersion`, `currentPublishedVersionId`, `latestAvailableVersion`, `releaseNotes`, and calls `applicationService.refreshDownloadAvailabilityFromVersion`.
  - **Rollback (`rollbackVersion` L198–252):** Mode 1 (`newVersionNumber` blank): directly republishes an older version as current; Mode 2 (`newVersionNumber` provided): clones the older version (`sourceVersionId = target.getId()`) *and* deep-copies all its `ApplicationAsset` rows into a brand-new `PUBLISHED` version so version history never shrinks!

---
### 7.8 `download` Package (7 Files)

#### 94–95. Controllers (`download/controller/`)
- `AdminDownloadStatsController.java` (41 lines): `GET /api/v1/admin/downloads/stats` and `GET /api/v1/admin/apps/{appId}/downloads/stats` (`recentLimit`, clamped `1..100`).
- `PublicDownloadController.java` (112 lines):
  - `GET /assets/{assetId}/download` & `GET /apps/{slug}/versions/{versionId}/assets/{assetId}/download` (`?redirect=true|false`): Records a download event, then returns either `302 Found` redirect (`Location: <downloadUrl>`) or `200 OK` JSON (`DownloadLinkResponse`).
  - `GET /assets/{assetId}/file` & `GET /apps/{slug}/versions/{versionId}/assets/{assetId}/file`: **Branded streaming proxy!** Solves browser/GitHub filename confusion (e.g., turning `app-debug.apk` into `smart-sleep-timer-v1.0.apk`) via `AssetProxyStreamService` + supports `?session=` query parameter or `X-Anonymous-Session` header.

#### 96. Download DTOs (`download/dto/DownloadDtos.java` — 64 lines)
- Container `final class` holding 5 records: `DownloadLinkResponse` (includes resolved `fileName`, `downloadUrl`, `sha256Checksum`, `fileSize`), `PlatformDownloadCount(platform, count)`, `VersionDownloadCount(versionId, versionNumber, count)`, `RecentDownloadResponse` (explicitly omits IPs!), and `DownloadStatsResponse`.

#### 97–98. Entity & Repository (`download/entity/` & `download/repository/`)
- `DownloadEvent.java` (63 lines): `@Table(name = "download_events")` storing `@ManyToOne` links to `Application`, `ApplicationVersion`, `ApplicationAsset`, `downloadedAt` UTC timestamp, `Platform`, optional `anonymousSessionId` (zero IP addresses stored!).
- `DownloadEventRepository.java` (46 lines): JPQL `GROUP BY` aggregations returning `PlatformCountProjection` and `VersionCountProjection` interfaces, plus `JOIN FETCH` recent-event queries avoiding lazy N+1 fetches.

#### 99–100. Services (`download/service/`)
- `DownloadService.java` (228 lines):
  - `recordAndResolveDownload` (L50–55) & `recordAndResolveScopedDownload` (L57–73): Ensures the app *and* version are `PUBLISHED` (prevents public access to drafts!).
  - `recordDownloadInternal` (L122–155): Inserts `DownloadEvent`, atomically increments both `ApplicationAsset.downloadCount` & `Application.totalDownloads`, computes clean branded filename via `resolveDownloadFileName`.
  - `resolveDownloadFileName` (L161–196): Regex `GENERIC_BUILD_FILE_PATTERN` detects generic Android/CI names (`app-debug.apk`, `app-release.apk`, `app.aab`, `build.apk`, `output.apk`, etc.) and generates `<appSlug>-v<version>.<ext>` while preserving custom descriptive filenames!
- `AssetProxyStreamService.java` (171 lines):
  - Constructs a JDK `HttpClient` with `Redirect.NEVER` (disables automatic blind redirects so hackers can't bounce a public URL into `http://169.254.169.254`!).
  - `openValidatedStream` (L82–146): Loops up to `MAX_REDIRECTS = 5`, runs `urlValidationService.validateExternalUrl` before *every single HTTP hop*, and resolves relative `Location` redirects safely.
  - `streamAsset` (L47–80): Streams response body in `32_768`-byte chunks (`StreamingResponseBody`), sets `ContentDisposition.attachment().filename(...)`, `Content-Length` if upstream reports it, and `X-Content-Type-Options: nosniff`.

---

### 7.9 `update` Package (3 Files)

#### 101. `update/controller/PublicUpdateController.java` (54 lines)
- `GET /api/v1/public/apps/{slug}/updates` (`?installedVersion=...&platform=...`): Single-app update check.
- `GET /api/v1/public/updates` (`?platform=...`): Unified update status list across all published apps.
- `POST /api/v1/public/updates/check`: Batch update check accepting `{ checks: [{ slug, installedVersion }] }` from client apps.

#### 102. `update/dto/UpdateDtos.java` (53 lines)
- Four records: `AppUpdateInfoResponse` (combines `hasDownloadableRelease`, `latestVersion`, `installedVersion`, `updateAvailable`, `releaseNotes`, `assets`, AND `WebDeploymentUpdateInfo webDeployment` — never conflates commits with APK releases!), `WebDeploymentUpdateInfo`, `BatchUpdateCheckRequest`, `InstalledAppCheck`.

#### 103. `update/service/UpdateDetectionService.java` (137 lines)
- Builds unified `AppUpdateInfoResponse`: finds `PUBLISHED` version assets matching optional `Platform` filter, compares `installedVersion` vs `latestVersion` *only* when the client explicitly supplies `installedVersion` using `VersionValidator.isUpdateAvailable`, and builds `WebDeploymentUpdateInfo` only when `app.getLastSuccessfulDeploymentId() != null`.

---

### 7.10 `github` Package (8 Files)

#### 104. `github/client/GitHubApiClient.java` (238 lines)
- Builds Spring `RestClient` with base URL (`https://api.github.com`), `Accept: application/vnd.github+json`, `X-GitHub-Api-Version: 2022-11-28`, timeouts (`5s`/`10s`), and optional Bearer token header (`app.github.token`, *never logged or returned*).
- Calls: `fetchRepository`, `fetchCommits`, `fetchReleases`, `fetchTags`.
- `executeWithRetry` (L99–163): Retries `5xx` server glitches and transient network errors up to `maxRetries` (`2`) with backoff (`400ms * attempt`); detects GitHub primary/secondary rate limits (`429` or `403` with `X-RateLimit-Remaining: 0`) and maps clean `ExternalIntegrationException` statuses (`404`, `502`, `503`).
- Lines 184–237: Nested Jackson DTO records (`RepoInfo`, `CommitInfo`, `CommitDetail`, `CommitAuthor`, `ReleaseInfo`, `ReleaseAssetInfo`, `TagInfo`) with `@JsonIgnoreProperties(ignoreUnknown = true)`.

#### 105–107. Controllers, DTOs, Entity & Repository (`github/`)
- `AdminGitHubController.java` (72 lines): `/api/v1/admin/apps/{appId}/github` — `GET` status, `POST /connect`, `POST /sync`, `GET /commits`, `GET /releases`, `DELETE` disconnect.
- `GitHubDtos.java` (89 lines): `ConnectGitHubRepoRequest`, `GitHubRepositoryResponse`, `GitHubSyncResultResponse`, `GitHubCommitResponse`, `GitHubReleaseSummaryResponse`.
- `GitHubSyncStatus.java` (9 lines): `CONNECTED`, `SYNCING`, `SYNCED`, `ERROR`, `DISCONNECTED`.
- `GitHubRepository.java` (116 lines): `@Table(name = "github_repositories")` storing 1-to-1 `@OneToOne Application`, `repositoryUrl`, `owner`, `repoName`, `defaultBranch`, `syncStatus`, `autoSyncEnabled`, `autoPublishReleases`, `lastSyncedAt`, `lastSyncError`, `latestCommitSha/Message/At`, `latestReleaseTag`, `webhookConfigured`.
- `GitHubRepositoryRepository.java` (17 lines): Lookups by `applicationId`, `(owner, repoName)` ignore-case, and scheduled `findEnabledForAutoSync()`.

#### 108–109. Services (`github/service/`)
- `GitHubIntegrationService.java` (516 lines):
  - Uses programmatic **`TransactionTemplate`** instead of method-level `@Transactional` during `syncRepository` (L125–203) so external HTTP calls to GitHub *never* hold PostgreSQL database connections open!
  - `upsertVersionFromRelease` (L315–393): Skips `draft` / `prerelease` GitHub releases; strips leading `"v"` (`normalizeVersionFromTag`), validates version format, looks up existing version; **skips updating if status is already `PUBLISHED`** (immutability!), creates/replaces assets inferring `AssetFileType` (`inferFileType`: `.apk`->`APK`, `.aab`->`AAB`, `.exe`->`EXE`, `.msi`->`MSI`, `.zip`->`ZIP`, `.dmg`->`DMG`, `.appimage`->`APPIMAGE`, `.deb`->`DEB`, `.tar.gz`/`.tgz`->`TAR_GZ`) and `Platform` (`inferPlatform`), marks `AVAILABLE` or auto-publishes *only* if `repo.isAutoPublishReleases()` is explicitly `true`.
  - `processGitHubWebhook` (L238–303): Handles `ping` (marks `webhookConfigured=true`), `release` (`published`/`released`/`edited` -> calls `upsertVersionFromRelease`), and `push` (updates commit metadata only — *never* creates a fake APK release on push!).
- `GitHubScheduledSyncJob.java` (47 lines): Runs on `@Scheduled(cron = "${app.github.sync-cron:0 */30 * * * *}")`; when `app.github.syncEnabled=true`, loops enabled repos and catches failures individually so one failing repo never halts others.

---

### 7.11 `deployment` Package (15 Files)

#### 110–111. Controllers (`deployment/controller/`)
- `AdminDeploymentController.java` (73 lines): `GET /admin/deployments`, `GET /admin/apps/{appId}/deployments`, `POST /admin/apps/{appId}/deployments`, `PATCH /admin/deployments/{deploymentId}/status`. (Contains nested `UpdateDeploymentStatusRequest` record at L68).
- `PublicDeploymentController.java` (29 lines): `GET /api/v1/public/apps/{slug}/deployments/latest` returns public latest *successful* production snapshot.

#### 112–118. DTOs, Entities, Mapper & Repository (`deployment/`)
- `DeploymentDtos.java` (91 lines): `DeploymentResponse`, `PublicDeploymentStatusResponse`, `ManualDeploymentRequest`, `ParsedDeploymentWebhook`.
- `DeploymentProvider.java` (11 lines): `VERCEL`, `RENDER`, `NETLIFY`, `GITHUB_ACTIONS`, `CUSTOM`, `MANUAL`.
- `DeploymentEnvironment.java` (7 lines): `PRODUCTION`, `PREVIEW`, `STAGING`.
- `DeploymentStatus.java` (9 lines): `QUEUED`, `BUILDING`, `SUCCESS`, `FAILED`, `CANCELED`.
- `Deployment.java` (99 lines): `@Table(name = "deployments", uniqueConstraints = uq_deployment_provider_ext_id)` — stores `provider`, `environment`, `commitSha`, `branch`, `deploymentUrl`, `status`, `deployedAt`, `providerDeploymentId`, `metadata`.
- `DeploymentMapper.java` (28 lines) & `DeploymentRepository.java` (23 lines).

#### 119–123. Strategy Pattern Webhook Parsers (`deployment/provider/` — 5 files)
- `DeploymentWebhookParser.java` (10 lines): Common strategy interface (`supportedProvider()`, `parse(JsonNode, String)`).
- `VercelDeploymentWebhookParser.java` (82 lines), `RenderDeploymentWebhookParser.java` (81 lines), `NetlifyDeploymentWebhookParser.java` (65 lines), `CustomDeploymentWebhookParser.java` (71 lines): Four `@Component` implementations Spring auto-collects into a `List<DeploymentWebhookParser>` and indexes by `Map<DeploymentProvider, DeploymentWebhookParser>` inside `DeploymentService`! Each translates vendor-specific JSON fields (`readyState`, `target`, `type`, `deploy_id`, `meta.githubCommitSha`, etc.) into unified `ParsedDeploymentWebhook`.

#### 124. `deployment/service/DeploymentService.java` (269 lines)
- Matches webhook payloads to an `Application` via explicit UUID, slug, connected `GitHubRepository(owner, repoName)`, or hostname matching `productionWebsiteUrl` (`resolveTargetApplication` L252–268).
- Idempotently upserts `Deployment` using `(provider, providerDeploymentId)`.
- `syncApplicationDeploymentSnapshotIfSuccessfulProduction` (L238–250): **Only updates live web status on `Application` when `environment == PRODUCTION && status == SUCCESS`!** Failed or preview builds are preserved in history without falsely marking production live!

---

### 7.12 `webhook` Package (8 Files)

#### 125–126. Controllers (`webhook/controller/`)
- `AdminWebhookController.java` (35 lines): `GET /api/v1/admin/webhooks/events` lets admins inspect recent webhook deliveries, signature status, and errors.
- `WebhookController.java` (54 lines):
  - `POST /api/v1/integrations/webhooks/github`: Reads raw `byte[] rawBody` (critical! Re-serializing parsed JSON could alter whitespace/key order and break HMAC hashes!), extracts `X-GitHub-Event`, `X-GitHub-Delivery`, `X-Hub-Signature-256`.
  - `POST /api/v1/integrations/webhooks/deployments/{provider}`: Dispatches `vercel`, `render`, `netlify`, `custom` using provider-specific signature headers (`x-vercel-signature`, `Render-Signature`, `X-Webhook-Signature`).

#### 127–131. Entities, Repository & Security (`webhook/`)
- `WebhookSource.java` (9 lines): `GITHUB`, `VERCEL`, `RENDER`, `NETLIFY`, `CUSTOM`.
- `WebhookProcessingStatus.java` (8 lines): `RECEIVED`, `PROCESSED`, `IGNORED`, `FAILED`.
- `WebhookEvent.java` (78 lines): `@Table(name = "webhook_events")` storing audit record (`source`, `eventType`, `deliveryId`, `signatureValid`, `processingStatus`, nullable `application`, raw `payload`, `errorMessage`, `receivedAt`, `processedAt`).
- `WebhookEventRepository.java` (12 lines): Ordered pagination query for admin logs.
- `WebhookSignatureVerifier.java` (103 lines):
  - `verifyGitHubSignature`: Computes `HmacSHA256` with `sha256=` prefix check.
  - `verifyDeploymentSignature`: Vercel uses `HmacSHA1`; Render supports both timestamped `t=...,v1=...` HMAC-SHA256 (enforcing 5-minute replay window!) and raw `sha256=`; Netlify & Custom use `HmacSHA256`.
  - `constantTimeEqualsHex`: Uses `MessageDigest.isEqual(...)` to defeat cryptographic timing attacks.
  - Rejects all signatures if configured secret is blank (fail-closed!).

#### 132. `webhook/service/WebhookService.java` (215 lines)
- Validates HMAC signature **before** parsing JSON -> if invalid, logs `FAILED` `WebhookEvent` (`signatureValid = false`) and throws `UnauthorizedException` (HTTP `401`).
- Parses JSON body with Jackson `ObjectMapper`, routes valid events to `GitHubIntegrationService` or `DeploymentService`, updates `WebhookEvent` (`PROCESSED` if matched to an app, `IGNORED` if no matching repo/app, `FAILED` on exception), and returns `WebhookReceiptResponse(eventId, status)` (`200 OK` on match/ignore). Nested DTOs: `WebhookReceiptResponse` and `WebhookEventSummary` (L201–213).

*(Note: Count check across subsections 7.1–7.12: `1 + 4 + 18 + 17 + 31 + 10 + 12 + 7 + 3 + 8 + 15 + 8 = 134` main Java files — every single file in `Backend/src/main/java` is accounted for!)*

---

## 8. Automated Tests (`src/test/java` — 10 Suites)

| Test Class | Scope & What It Proves |
| :--- | :--- |
| `support/BaseIntegrationTest.java` | Shared `@SpringBootTest` + `MockMvc` base harness with dynamic H2 PostgreSQL-mode test setup and rate-limit resets. |
| `config/DatabaseUrlEnvironmentPostProcessorTest.java` | Verifies `postgresql://` & `postgres://` URL rewriting, URL-encoded special passwords, and SSL query parameters. |
| `common/validation/ValidationUnitTest.java` | Tests `UrlValidationService` SSRF blocks (`127.0.0.1`, `169.254.169.254`, private LANs, HTTP vs HTTPS), `SlugUtils`, and `VersionValidator` SemVer & pre-release ordering. |
| `download/service/DownloadNamingUnitTest.java` | Verifies `DownloadService.resolveDownloadFileName` turns generic APK names (`app-debug.apk`) into branded filenames (`<slug>-v<version>.apk`) while keeping custom names intact. |
| `auth/AuthAndSecurityIntegrationTest.java` | Full login, JWT access auth, refresh rotation, stolen-token family revocation (`401`), BCrypt secrecy, logout, and rate-limiting (`429`). |
| `application/ApplicationLifecycleIntegrationTest.java` | App CRUD, duplicate slug rejection (`409`), publish/unpublish/archive visibility rules, version immutability, asset management, rollback modes, and download tracking. |
| `application/StorefrontExtrasIntegrationTest.java` | Public catalog filtering/pagination, category management, screenshots, `/sitemap.xml`, and dashboard stats. |
| `github/GitHubIntegrationTest.java` | Uses OkHttp `MockWebServer` to verify repository sync, release/asset import, non-auto-publish safety, `403` rate limit retry handling, and failed API handling. |
| `deployment/DeploymentAndWebhookIntegrationTest.java` | Verifies HMAC signatures for GitHub/Vercel/Render/Custom webhooks, rejects invalid secrets with `401`, ensures failed/preview deploys never overwrite live production status, and tests update detection endpoints. |
| `integration/PostgresTestcontainersIntegrationTest.java` | Runs real migrations (`V1`–`V3`) & end-to-end flows inside an ephemeral `postgres:16-alpine` Docker container via Testcontainers. |

---

## 9. Lifecycle & Database Relationship Diagrams

### 9.1 Application & Version Lifecycle States (Why Live Builds Stay Safe)

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Admin creates app or draft version
    DRAFT --> AVAILABLE: GitHub Webhook syncs new release (autoPublish = false)
    DRAFT --> PUBLISHED: Admin clicks Publish
    AVAILABLE --> PUBLISHED: Admin approves OR autoPublish = true
    PUBLISHED --> ARCHIVED: Admin archives app or retires old version
    PUBLISHED --> PUBLISHED: Rollback clones earlier build into new version number (never edits old live build!)
```

### 9.2 Complete 13-Table PostgreSQL Database Schema (`V1__init.sql`)

```mermaid
erDiagram
    ADMIN_USERS ||--o{ REFRESH_TOKENS : "has token families"
    APPLICATION_CATEGORIES ||--o{ APPLICATIONS : "groups"
    APPLICATIONS ||--o{ APPLICATION_TAGS : "has"
    APPLICATIONS ||--o{ APPLICATION_PLATFORMS : "supports"
    APPLICATIONS ||--o{ APPLICATION_SCREENSHOTS : "displays"
    APPLICATIONS ||--o{ APPLICATION_VERSIONS : "releases"
    APPLICATIONS ||--o| GITHUB_REPOSITORIES : "links 1-to-1"
    APPLICATIONS ||--o{ DEPLOYMENTS : "tracks"
    APPLICATIONS ||--o{ DOWNLOAD_EVENTS : "records"
    APPLICATIONS ||--o{ WEBHOOK_EVENTS : "logs"
    APPLICATION_VERSIONS ||--o{ APPLICATION_ASSETS : "contains files"
    APPLICATION_VERSIONS ||--o{ DOWNLOAD_EVENTS : "downloaded as"
    APPLICATION_ASSETS ||--o{ DOWNLOAD_EVENTS : "served via"
```
