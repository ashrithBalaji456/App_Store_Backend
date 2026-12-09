-- Ashrith Labs Personal App Store - Initial Database Schema
-- All timestamps stored in UTC (TIMESTAMP WITH TIME ZONE); all primary keys use UUID.

CREATE TABLE admin_users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    role VARCHAR(50) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    admin_user_id UUID NOT NULL REFERENCES admin_users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    family_id UUID NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at TIMESTAMP WITH TIME ZONE,
    replaced_by_token_id UUID,
    user_agent VARCHAR(512),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_refresh_tokens_admin_user ON refresh_tokens(admin_user_id);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens(family_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

CREATE TABLE application_categories (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    slug VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    icon_name VARCHAR(100),
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_categories_display_order ON application_categories(display_order, name);

CREATE TABLE applications (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(160) NOT NULL UNIQUE,
    short_description VARCHAR(300),
    detailed_description TEXT,
    icon_url VARCHAR(1024),
    category_id UUID REFERENCES application_categories(id) ON DELETE SET NULL,
    application_type VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    featured_order INTEGER,
    github_repository_url VARCHAR(1024),
    github_owner VARCHAR(150),
    github_repo_name VARCHAR(150),
    production_website_url VARCHAR(1024),
    android_download_available BOOLEAN NOT NULL DEFAULT FALSE,
    windows_download_available BOOLEAN NOT NULL DEFAULT FALSE,
    other_download_available BOOLEAN NOT NULL DEFAULT FALSE,
    current_published_version VARCHAR(100),
    current_published_version_id UUID,
    latest_available_version VARCHAR(100),
    release_notes TEXT,
    last_successful_deployment_id UUID,
    last_deployed_commit_sha VARCHAR(64),
    last_deployed_at TIMESTAMP WITH TIME ZONE,
    last_deployment_url VARCHAR(1024),
    last_deployment_status VARCHAR(40),
    total_downloads BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_applications_status ON applications(status);
CREATE INDEX idx_applications_type ON applications(application_type);
CREATE INDEX idx_applications_category ON applications(category_id);
CREATE INDEX idx_applications_featured ON applications(featured, featured_order);
CREATE INDEX idx_applications_name ON applications(name);

CREATE TABLE application_tags (
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    tag VARCHAR(80) NOT NULL,
    PRIMARY KEY (application_id, tag)
);

CREATE INDEX idx_application_tags_tag ON application_tags(tag);

CREATE TABLE application_platforms (
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    platform VARCHAR(40) NOT NULL,
    PRIMARY KEY (application_id, platform)
);

CREATE INDEX idx_application_platforms_platform ON application_platforms(platform);

CREATE TABLE application_screenshots (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    image_url VARCHAR(1024) NOT NULL,
    caption VARCHAR(255),
    platform VARCHAR(40),
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_screenshots_app_order ON application_screenshots(application_id, display_order);

CREATE TABLE application_versions (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    version_number VARCHAR(100) NOT NULL,
    release_name VARCHAR(200),
    release_notes TEXT,
    release_date TIMESTAMP WITH TIME ZONE,
    minimum_supported_version VARCHAR(100),
    status VARCHAR(30) NOT NULL,
    github_release_id BIGINT,
    github_release_url VARCHAR(1024),
    github_release_tag VARCHAR(150),
    source_version_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_app_version_number UNIQUE (application_id, version_number)
);

CREATE INDEX idx_versions_app_status ON application_versions(application_id, status);
CREATE INDEX idx_versions_app_published_at ON application_versions(application_id, published_at);

CREATE TABLE application_assets (
    id UUID PRIMARY KEY,
    version_id UUID NOT NULL REFERENCES application_versions(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(30) NOT NULL,
    platform VARCHAR(40) NOT NULL,
    file_size BIGINT,
    download_url VARCHAR(2048) NOT NULL,
    storage_provider VARCHAR(40) NOT NULL,
    sha256_checksum VARCHAR(64),
    download_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_assets_version ON application_assets(version_id);
CREATE INDEX idx_assets_platform ON application_assets(platform);

CREATE TABLE github_repositories (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL UNIQUE REFERENCES applications(id) ON DELETE CASCADE,
    repository_url VARCHAR(1024) NOT NULL,
    owner VARCHAR(150) NOT NULL,
    repo_name VARCHAR(150) NOT NULL,
    default_branch VARCHAR(120),
    sync_status VARCHAR(40) NOT NULL,
    auto_sync_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    auto_publish_releases BOOLEAN NOT NULL DEFAULT FALSE,
    last_synced_at TIMESTAMP WITH TIME ZONE,
    last_sync_error TEXT,
    latest_commit_sha VARCHAR(64),
    latest_commit_message VARCHAR(500),
    latest_commit_at TIMESTAMP WITH TIME ZONE,
    latest_release_tag VARCHAR(150),
    webhook_configured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_github_owner_repo ON github_repositories(owner, repo_name);

CREATE TABLE deployments (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    provider VARCHAR(40) NOT NULL,
    environment VARCHAR(30) NOT NULL,
    commit_sha VARCHAR(64),
    branch VARCHAR(150),
    deployment_url VARCHAR(1024),
    status VARCHAR(30) NOT NULL,
    deployed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    provider_deployment_id VARCHAR(255),
    metadata TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_deployment_provider_ext_id UNIQUE (provider, provider_deployment_id)
);

CREATE INDEX idx_deployments_app_env_status ON deployments(application_id, environment, status, deployed_at);

CREATE TABLE download_events (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    version_id UUID NOT NULL REFERENCES application_versions(id) ON DELETE CASCADE,
    asset_id UUID NOT NULL REFERENCES application_assets(id) ON DELETE CASCADE,
    downloaded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    platform VARCHAR(40) NOT NULL,
    anonymous_session_id VARCHAR(128)
);

CREATE INDEX idx_downloads_app_time ON download_events(application_id, downloaded_at);
CREATE INDEX idx_downloads_version ON download_events(version_id);
CREATE INDEX idx_downloads_asset ON download_events(asset_id);
CREATE INDEX idx_downloads_platform ON download_events(platform);

CREATE TABLE webhook_events (
    id UUID PRIMARY KEY,
    source VARCHAR(40) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    delivery_id VARCHAR(255),
    signature_valid BOOLEAN NOT NULL,
    processing_status VARCHAR(30) NOT NULL,
    application_id UUID REFERENCES applications(id) ON DELETE SET NULL,
    payload TEXT NOT NULL,
    error_message TEXT,
    received_at TIMESTAMP WITH TIME ZONE NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_webhook_source_status ON webhook_events(source, processing_status, received_at);
CREATE INDEX idx_webhook_delivery_id ON webhook_events(delivery_id);
