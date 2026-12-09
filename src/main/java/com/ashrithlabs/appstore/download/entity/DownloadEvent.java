package com.ashrithlabs.appstore.download.entity;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "download_events")
public class DownloadEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private ApplicationVersion version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private ApplicationAsset asset;

    @Column(name = "downloaded_at", nullable = false, updatable = false)
    private Instant downloadedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Platform platform;

    @Column(name = "anonymous_session_id", length = 128)
    private String anonymousSessionId;

    @PrePersist
    void onCreate() {
        if (this.downloadedAt == null) {
            this.downloadedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Application getApplication() { return application; }
    public void setApplication(Application application) { this.application = application; }
    public ApplicationVersion getVersion() { return version; }
    public void setVersion(ApplicationVersion version) { this.version = version; }
    public ApplicationAsset getAsset() { return asset; }
    public void setAsset(ApplicationAsset asset) { this.asset = asset; }
    public Instant getDownloadedAt() { return downloadedAt; }
    public void setDownloadedAt(Instant downloadedAt) { this.downloadedAt = downloadedAt; }
    public Platform getPlatform() { return platform; }
    public void setPlatform(Platform platform) { this.platform = platform; }
    public String getAnonymousSessionId() { return anonymousSessionId; }
    public void setAnonymousSessionId(String anonymousSessionId) { this.anonymousSessionId = anonymousSessionId; }
}
