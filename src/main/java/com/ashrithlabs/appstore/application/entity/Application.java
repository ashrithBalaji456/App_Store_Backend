package com.ashrithlabs.appstore.application.entity;

import com.ashrithlabs.appstore.common.model.Platform;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "applications")
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String slug;

    @Column(name = "short_description", length = 300)
    private String shortDescription;

    @Column(name = "detailed_description", columnDefinition = "TEXT")
    private String detailedDescription;

    @Column(name = "icon_url", length = 1024)
    private String iconUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private ApplicationCategory category;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "application_tags", joinColumns = @JoinColumn(name = "application_id"))
    @Column(name = "tag", length = 80, nullable = false)
    private Set<String> tags = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "application_platforms", joinColumns = @JoinColumn(name = "application_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "platform", length = 40, nullable = false)
    private Set<Platform> supportedPlatforms = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "application_type", nullable = false, length = 40)
    private ApplicationType applicationType = ApplicationType.OTHER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.DRAFT;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(name = "featured_order")
    private Integer featuredOrder;

    @Column(name = "github_repository_url", length = 1024)
    private String githubRepositoryUrl;

    @Column(name = "github_owner", length = 150)
    private String githubOwner;

    @Column(name = "github_repo_name", length = 150)
    private String githubRepoName;

    @Column(name = "production_website_url", length = 1024)
    private String productionWebsiteUrl;

    @Column(name = "android_download_available", nullable = false)
    private boolean androidDownloadAvailable = false;

    @Column(name = "windows_download_available", nullable = false)
    private boolean windowsDownloadAvailable = false;

    @Column(name = "other_download_available", nullable = false)
    private boolean otherDownloadAvailable = false;

    @Column(name = "current_published_version", length = 100)
    private String currentPublishedVersion;

    @Column(name = "current_published_version_id")
    private UUID currentPublishedVersionId;

    @Column(name = "latest_available_version", length = 100)
    private String latestAvailableVersion;

    @Column(name = "release_notes", columnDefinition = "TEXT")
    private String releaseNotes;

    @Column(name = "last_successful_deployment_id")
    private UUID lastSuccessfulDeploymentId;

    @Column(name = "last_deployed_commit_sha", length = 64)
    private String lastDeployedCommitSha;

    @Column(name = "last_deployed_at")
    private Instant lastDeployedAt;

    @Column(name = "last_deployment_url", length = 1024)
    private String lastDeploymentUrl;

    @Column(name = "last_deployment_status", length = 40)
    private String lastDeploymentStatus;

    @Column(name = "total_downloads", nullable = false)
    private long totalDownloads = 0L;

    @Column(name = "website_visits", nullable = false)
    private long websiteVisits = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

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
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getDetailedDescription() { return detailedDescription; }
    public void setDetailedDescription(String detailedDescription) { this.detailedDescription = detailedDescription; }
    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }
    public ApplicationCategory getCategory() { return category; }
    public void setCategory(ApplicationCategory category) { this.category = category; }
    public Set<String> getTags() { return tags; }
    public void setTags(Set<String> tags) { this.tags = tags; }
    public Set<Platform> getSupportedPlatforms() { return supportedPlatforms; }
    public void setSupportedPlatforms(Set<Platform> supportedPlatforms) { this.supportedPlatforms = supportedPlatforms; }
    public ApplicationType getApplicationType() { return applicationType; }
    public void setApplicationType(ApplicationType applicationType) { this.applicationType = applicationType; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public Integer getFeaturedOrder() { return featuredOrder; }
    public void setFeaturedOrder(Integer featuredOrder) { this.featuredOrder = featuredOrder; }
    public String getGithubRepositoryUrl() { return githubRepositoryUrl; }
    public void setGithubRepositoryUrl(String githubRepositoryUrl) { this.githubRepositoryUrl = githubRepositoryUrl; }
    public String getGithubOwner() { return githubOwner; }
    public void setGithubOwner(String githubOwner) { this.githubOwner = githubOwner; }
    public String getGithubRepoName() { return githubRepoName; }
    public void setGithubRepoName(String githubRepoName) { this.githubRepoName = githubRepoName; }
    public String getProductionWebsiteUrl() { return productionWebsiteUrl; }
    public void setProductionWebsiteUrl(String productionWebsiteUrl) { this.productionWebsiteUrl = productionWebsiteUrl; }
    public boolean isAndroidDownloadAvailable() { return androidDownloadAvailable; }
    public void setAndroidDownloadAvailable(boolean androidDownloadAvailable) { this.androidDownloadAvailable = androidDownloadAvailable; }
    public boolean isWindowsDownloadAvailable() { return windowsDownloadAvailable; }
    public void setWindowsDownloadAvailable(boolean windowsDownloadAvailable) { this.windowsDownloadAvailable = windowsDownloadAvailable; }
    public boolean isOtherDownloadAvailable() { return otherDownloadAvailable; }
    public void setOtherDownloadAvailable(boolean otherDownloadAvailable) { this.otherDownloadAvailable = otherDownloadAvailable; }
    public String getCurrentPublishedVersion() { return currentPublishedVersion; }
    public void setCurrentPublishedVersion(String currentPublishedVersion) { this.currentPublishedVersion = currentPublishedVersion; }
    public UUID getCurrentPublishedVersionId() { return currentPublishedVersionId; }
    public void setCurrentPublishedVersionId(UUID currentPublishedVersionId) { this.currentPublishedVersionId = currentPublishedVersionId; }
    public String getLatestAvailableVersion() { return latestAvailableVersion; }
    public void setLatestAvailableVersion(String latestAvailableVersion) { this.latestAvailableVersion = latestAvailableVersion; }
    public String getReleaseNotes() { return releaseNotes; }
    public void setReleaseNotes(String releaseNotes) { this.releaseNotes = releaseNotes; }
    public UUID getLastSuccessfulDeploymentId() { return lastSuccessfulDeploymentId; }
    public void setLastSuccessfulDeploymentId(UUID lastSuccessfulDeploymentId) { this.lastSuccessfulDeploymentId = lastSuccessfulDeploymentId; }
    public String getLastDeployedCommitSha() { return lastDeployedCommitSha; }
    public void setLastDeployedCommitSha(String lastDeployedCommitSha) { this.lastDeployedCommitSha = lastDeployedCommitSha; }
    public Instant getLastDeployedAt() { return lastDeployedAt; }
    public void setLastDeployedAt(Instant lastDeployedAt) { this.lastDeployedAt = lastDeployedAt; }
    public String getLastDeploymentUrl() { return lastDeploymentUrl; }
    public void setLastDeploymentUrl(String lastDeploymentUrl) { this.lastDeploymentUrl = lastDeploymentUrl; }
    public String getLastDeploymentStatus() { return lastDeploymentStatus; }
    public void setLastDeploymentStatus(String lastDeploymentStatus) { this.lastDeploymentStatus = lastDeploymentStatus; }
    public long getTotalDownloads() { return totalDownloads; }
    public void setTotalDownloads(long totalDownloads) { this.totalDownloads = totalDownloads; }
    public long getWebsiteVisits() { return websiteVisits; }
    public void setWebsiteVisits(long websiteVisits) { this.websiteVisits = websiteVisits; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
