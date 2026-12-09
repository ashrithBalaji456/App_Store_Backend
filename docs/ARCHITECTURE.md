# Ashrith Labs — Personal App Store Backend Architecture

## 1. Architectural Overview

**Ashrith Labs** is built as a **modular monolith** using **Java 21** and **Spring Boot 3.x**, organized into clean, cohesive domain modules within a layered architecture.

### Design Principles
- **Modular Monolith**: Single deployable Spring Boot application with strict internal package boundaries (`auth`, `application`, `version`, `asset`, `github`, `deployment`, `update`, `download`, `webhook`, `common`).
- **Stateless REST API**: JSON-over-HTTPS REST endpoints versioned under `/api/v1/**`, backed by JWT access tokens and database-backed rotating refresh tokens.
- **Public vs. Admin Separation**:
  - Public endpoints (`/api/v1/public/**`) serve only `PUBLISHED` applications and `PUBLISHED` versions—never exposing `DRAFT`/`ARCHIVED` items, admin credentials, refresh tokens, or external API tokens.
  - Admin endpoints (`/api/v1/admin/**`) require `ROLE_ADMIN` authentication.
  - Integration webhook endpoints (`/api/v1/integrations/webhooks/**`) verify cryptographic signatures before processing events.
- **UTC Timestamps & UUID Primary Keys**: Every entity uses `UUID` primary keys and `Instant` (PostgreSQL `TIMESTAMPTZ`) stored in UTC.
- **Transaction Boundaries**: Multi-entity mutations (publishing versions, rolling back versions, recording downloads, processing releases/deployments) execute inside `@Transactional` boundaries.
- **External Resilience**: GitHub REST API calls use bounded timeouts, explicit rate-limit handling, retry with backoff for transient failures, and SSRF-safe URL validation.

---

## 2. Package Structure

```text
com.ashrithlabs.appstore
├── AppStoreApplication.java
├── config/                    # PlatformProperties, CorsConfig, OpenApiConfig, RestClientConfig, SchedulingConfig, Async/Jackson config
├── common/
│   ├── dto/                   # ApiErrorResponse, PageResponse
│   ├── exception/             # Domain exceptions + GlobalExceptionHandler
│   ├── validation/            # UrlValidationService (SSRF protection), VersionValidator
│   └── ratelimit/             # RateLimitService, RateLimitFilter, RateLimitProperties
├── auth/
│   ├── entity/                # AdminUser, RefreshToken
│   ├── repository/            # AdminUserRepository, RefreshTokenRepository
│   ├── security/              # JwtService, JwtAuthenticationFilter, SecurityConfig, AdminUserDetailsService
│   ├── dto/                   # LoginRequest, RefreshTokenRequest, AuthResponse, AdminProfileResponse
│   ├── service/               # AuthService, AdminBootstrapRunner
│   └── controller/            # AuthController (/api/v1/auth/**)
├── application/
│   ├── entity/                # Application, ApplicationCategory, ApplicationScreenshot, enums
│   ├── repository/            # ApplicationRepository, ApplicationCategoryRepository, ApplicationScreenshotRepository, Specifications
│   ├── dto/                   # Admin & Public App/Category/Screenshot DTOs
│   ├── mapper/                # ApplicationMapper
│   ├── service/               # ApplicationService, CategoryService, DashboardStatsService
│   └── controller/            # PublicApplicationController, AdminApplicationController, AdminCategoryController, AdminDashboardController
├── version/
│   ├── entity/                # ApplicationVersion, VersionStatus
│   ├── repository/            # ApplicationVersionRepository
│   ├── dto/                   # CreateVersionRequest, UpdateVersionRequest, VersionResponse, RollbackRequest
│   ├── mapper/                # VersionMapper
│   ├── service/               # VersionService
│   └── controller/            # PublicVersionController, AdminVersionController
├── asset/
│   ├── entity/                # ApplicationAsset, AssetFileType, AssetPlatform, StorageProvider
│   ├── repository/            # ApplicationAssetRepository
│   ├── dto/                   # CreateAssetRequest, UpdateAssetRequest, AssetResponse
│   ├── mapper/                # AssetMapper
│   ├── service/               # AssetService
│   └── controller/            # PublicAssetController, AdminAssetController
├── github/
│   ├── client/                # GitHubApiClient, GitHubApiException, GitHub DTOs
│   ├── entity/                # GitHubRepository, GitHubSyncStatus
│   ├── repository/            # GitHubRepositoryRepository
│   ├── dto/                   # ConnectGitHubRepoRequest, GitHubRepositoryResponse, GitHubSyncResultResponse, GitHubCommitResponse
│   ├── service/               # GitHubIntegrationService, GitHubScheduledSyncJob
│   └── controller/            # AdminGitHubController
├── deployment/
│   ├── entity/                # Deployment, DeploymentProvider, DeploymentEnvironment, DeploymentStatus
│   ├── repository/            # DeploymentRepository
│   ├── provider/              # DeploymentWebhookParser interface + Vercel/Render/Netlify/Custom parsers
│   ├── dto/                   # DeploymentResponse, ManualDeploymentRequest
│   ├── mapper/                # DeploymentMapper
│   ├── service/               # DeploymentService
│   └── controller/            # PublicDeploymentController, AdminDeploymentController
├── update/
│   ├── dto/                   # UpdateCheckResponse, AppUpdateSummaryResponse, WebDeploymentUpdateInfo
│   ├── service/               # UpdateDetectionService
│   └── controller/            # PublicUpdateController
├── download/
│   ├── entity/                # DownloadEvent
│   ├── repository/            # DownloadEventRepository
│   ├── dto/                   # DownloadResponse, DownloadStatsResponse, PlatformDownloadCount, VersionDownloadCount
│   ├── service/               # DownloadService
│   └── controller/            # PublicDownloadController, AdminDownloadStatsController
└── webhook/
    ├── entity/                # WebhookEvent, WebhookSource, WebhookProcessingStatus
    ├── repository/            # WebhookEventRepository
    ├── security/              # WebhookSignatureVerifier
    ├── service/               # WebhookService
    └── controller/            # WebhookController (/api/v1/integrations/webhooks/**)
```

---

## 3. Database Schema (PostgreSQL + Flyway)

### Entity Relationship Diagram

```mermaid
erDiagram
    ADMIN_USERS ||--o{ REFRESH_TOKENS : has
    APPLICATION_CATEGORIES ||--o{ APPLICATIONS : categorizes
    APPLICATIONS ||--o{ APPLICATION_SCREENSHOTS : has
    APPLICATIONS ||--o{ APPLICATION_VERSIONS : releases
    APPLICATIONS ||--o| GITHUB_REPOSITORIES : connects
    APPLICATIONS ||--o{ DEPLOYMENTS : tracks
    APPLICATIONS ||--o{ DOWNLOAD_EVENTS : logs
    APPLICATIONS ||--o{ WEBHOOK_EVENTS : references
    APPLICATION_VERSIONS ||--o{ APPLICATION_ASSETS : contains
    APPLICATION_VERSIONS ||--o{ DOWNLOAD_EVENTS : logs
    APPLICATION_ASSETS ||--o{ DOWNLOAD_EVENTS : logs
```

### Tables Overview
1. **`admin_users`**: Administrator accounts (`id`, `email` UNIQUE, `password_hash`, `display_name`, `role`, `enabled`, `last_login_at`, `created_at`, `updated_at`).
2. **`refresh_tokens`**: Hashed opaque refresh tokens with token-family tracking for rotation and reuse detection (`id`, `admin_user_id` FK, `token_hash` UNIQUE, `family_id`, `expires_at`, `revoked`, `revoked_at`, `replaced_by_token_id`, `user_agent`, `created_at`).
3. **`application_categories`**: Storefront categories (`id`, `name` UNIQUE, `slug` UNIQUE, `description`, `icon_name`, `display_order`, `created_at`, `updated_at`).
4. **`applications`**: Core app registry (`id`, `name`, `slug` UNIQUE, `short_description`, `detailed_description`, `icon_url`, `category_id` FK, `application_type`, `status`, `featured`, `featured_order`, `github_repository_url`, `github_owner`, `github_repo_name`, `production_website_url`, `android_download_available`, `windows_download_available`, `other_download_available`, `current_published_version`, `current_published_version_id`, `latest_available_version`, `release_notes`, `last_successful_deployment_id`, `last_deployed_commit_sha`, `last_deployed_at`, `last_deployment_url`, `last_deployment_status`, `total_downloads`, `created_at`, `updated_at`, `published_at`).
5. **`application_tags`**: Normalized tag collection (`application_id` FK, `tag`).
6. **`application_platforms`**: Normalized supported platforms (`application_id` FK, `platform`).
7. **`application_screenshots`**: Ordered app screenshots (`id`, `application_id` FK, `image_url`, `caption`, `platform`, `display_order`, `created_at`).
8. **`application_versions`**: Version history per application (`id`, `application_id` FK, `version_number`, `release_name`, `release_notes`, `release_date`, `minimum_supported_version`, `status`, `github_release_id`, `github_release_url`, `github_release_tag`, `source_version_id`, `created_at`, `updated_at`, `published_at`, UNIQUE `(application_id, version_number)`).
9. **`application_assets`**: Downloadable file metadata & links (`id`, `version_id` FK, `file_name`, `file_type`, `platform`, `file_size`, `download_url`, `storage_provider`, `sha256_checksum`, `download_count`, `created_at`, `updated_at`).
10. **`github_repositories`**: Optional GitHub connection & sync state (`id`, `application_id` FK UNIQUE, `repository_url`, `owner`, `repo_name`, `default_branch`, `sync_status`, `auto_sync_enabled`, `auto_publish_releases`, `last_synced_at`, `last_sync_error`, `latest_commit_sha`, `latest_commit_message`, `latest_commit_at`, `latest_release_tag`, `webhook_configured`, `created_at`, `updated_at`).
11. **`deployments`**: Deployment tracking per web/full-stack application (`id`, `application_id` FK, `provider`, `environment`, `commit_sha`, `branch`, `deployment_url`, `status`, `deployed_at`, `provider_deployment_id`, `metadata`, `created_at`, `updated_at`).
12. **`download_events`**: Privacy-preserving download analytics (`id`, `application_id` FK, `version_id` FK, `asset_id` FK, `downloaded_at`, `platform`, `anonymous_session_id`).
13. **`webhook_events`**: Incoming webhook audit trail (`id`, `source`, `event_type`, `delivery_id`, `signature_valid`, `processing_status`, `application_id` FK nullable, `payload`, `error_message`, `received_at`, `processed_at`).
