package com.ashrithlabs.appstore.version.entity;

import com.ashrithlabs.appstore.application.entity.Application;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "application_versions",
        uniqueConstraints = @UniqueConstraint(name = "uq_app_version_number", columnNames = {"application_id", "version_number"})
)
public class ApplicationVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(name = "version_number", nullable = false, length = 100)
    private String versionNumber;

    @Column(name = "release_name", length = 200)
    private String releaseName;

    @Column(name = "release_notes", columnDefinition = "TEXT")
    private String releaseNotes;

    @Column(name = "release_date")
    private Instant releaseDate;

    @Column(name = "minimum_supported_version", length = 100)
    private String minimumSupportedVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VersionStatus status = VersionStatus.DRAFT;

    @Column(name = "github_release_id")
    private Long githubReleaseId;

    @Column(name = "github_release_url", length = 1024)
    private String githubReleaseUrl;

    @Column(name = "github_release_tag", length = 150)
    private String githubReleaseTag;

    @Column(name = "source_version_id")
    private UUID sourceVersionId;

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
    public Application getApplication() { return application; }
    public void setApplication(Application application) { this.application = application; }
    public String getVersionNumber() { return versionNumber; }
    public void setVersionNumber(String versionNumber) { this.versionNumber = versionNumber; }
    public String getReleaseName() { return releaseName; }
    public void setReleaseName(String releaseName) { this.releaseName = releaseName; }
    public String getReleaseNotes() { return releaseNotes; }
    public void setReleaseNotes(String releaseNotes) { this.releaseNotes = releaseNotes; }
    public Instant getReleaseDate() { return releaseDate; }
    public void setReleaseDate(Instant releaseDate) { this.releaseDate = releaseDate; }
    public String getMinimumSupportedVersion() { return minimumSupportedVersion; }
    public void setMinimumSupportedVersion(String minimumSupportedVersion) { this.minimumSupportedVersion = minimumSupportedVersion; }
    public VersionStatus getStatus() { return status; }
    public void setStatus(VersionStatus status) { this.status = status; }
    public Long getGithubReleaseId() { return githubReleaseId; }
    public void setGithubReleaseId(Long githubReleaseId) { this.githubReleaseId = githubReleaseId; }
    public String getGithubReleaseUrl() { return githubReleaseUrl; }
    public void setGithubReleaseUrl(String githubReleaseUrl) { this.githubReleaseUrl = githubReleaseUrl; }
    public String getGithubReleaseTag() { return githubReleaseTag; }
    public void setGithubReleaseTag(String githubReleaseTag) { this.githubReleaseTag = githubReleaseTag; }
    public UUID getSourceVersionId() { return sourceVersionId; }
    public void setSourceVersionId(UUID sourceVersionId) { this.sourceVersionId = sourceVersionId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
