package com.ashrithlabs.appstore.github.entity;

import com.ashrithlabs.appstore.application.entity.Application;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "github_repositories")
public class GitHubRepository {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private Application application;

    @Column(name = "repository_url", nullable = false, length = 1024)
    private String repositoryUrl;

    @Column(nullable = false, length = 150)
    private String owner;

    @Column(name = "repo_name", nullable = false, length = 150)
    private String repoName;

    @Column(name = "default_branch", length = 120)
    private String defaultBranch;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_status", nullable = false, length = 40)
    private GitHubSyncStatus syncStatus = GitHubSyncStatus.CONNECTED;

    @Column(name = "auto_sync_enabled", nullable = false)
    private boolean autoSyncEnabled = true;

    @Column(name = "auto_publish_releases", nullable = false)
    private boolean autoPublishReleases = false;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    @Column(name = "last_sync_error", columnDefinition = "TEXT")
    private String lastSyncError;

    @Column(name = "latest_commit_sha", length = 64)
    private String latestCommitSha;

    @Column(name = "latest_commit_message", length = 500)
    private String latestCommitMessage;

    @Column(name = "latest_commit_at")
    private Instant latestCommitAt;

    @Column(name = "latest_release_tag", length = 150)
    private String latestReleaseTag;

    @Column(name = "webhook_configured", nullable = false)
    private boolean webhookConfigured = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Application getApplication() { return application; }
    public void setApplication(Application application) { this.application = application; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getRepoName() { return repoName; }
    public void setRepoName(String repoName) { this.repoName = repoName; }
    public String getDefaultBranch() { return defaultBranch; }
    public void setDefaultBranch(String defaultBranch) { this.defaultBranch = defaultBranch; }
    public GitHubSyncStatus getSyncStatus() { return syncStatus; }
    public void setSyncStatus(GitHubSyncStatus syncStatus) { this.syncStatus = syncStatus; }
    public boolean isAutoSyncEnabled() { return autoSyncEnabled; }
    public void setAutoSyncEnabled(boolean autoSyncEnabled) { this.autoSyncEnabled = autoSyncEnabled; }
    public boolean isAutoPublishReleases() { return autoPublishReleases; }
    public void setAutoPublishReleases(boolean autoPublishReleases) { this.autoPublishReleases = autoPublishReleases; }
    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
    public String getLastSyncError() { return lastSyncError; }
    public void setLastSyncError(String lastSyncError) { this.lastSyncError = lastSyncError; }
    public String getLatestCommitSha() { return latestCommitSha; }
    public void setLatestCommitSha(String latestCommitSha) { this.latestCommitSha = latestCommitSha; }
    public String getLatestCommitMessage() { return latestCommitMessage; }
    public void setLatestCommitMessage(String latestCommitMessage) { this.latestCommitMessage = latestCommitMessage; }
    public Instant getLatestCommitAt() { return latestCommitAt; }
    public void setLatestCommitAt(Instant latestCommitAt) { this.latestCommitAt = latestCommitAt; }
    public String getLatestReleaseTag() { return latestReleaseTag; }
    public void setLatestReleaseTag(String latestReleaseTag) { this.latestReleaseTag = latestReleaseTag; }
    public boolean isWebhookConfigured() { return webhookConfigured; }
    public void setWebhookConfigured(boolean webhookConfigured) { this.webhookConfigured = webhookConfigured; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
