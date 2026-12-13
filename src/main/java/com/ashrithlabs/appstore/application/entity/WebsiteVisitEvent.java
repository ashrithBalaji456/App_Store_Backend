package com.ashrithlabs.appstore.application.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "website_visit_events")
public class WebsiteVisitEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(name = "visited_at", nullable = false, updatable = false)
    private Instant visitedAt;

    @Column(name = "anonymous_session_id", length = 128)
    private String anonymousSessionId;

    @PrePersist
    void onCreate() {
        if (this.visitedAt == null) {
            this.visitedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Application getApplication() { return application; }
    public void setApplication(Application application) { this.application = application; }
    public Instant getVisitedAt() { return visitedAt; }
    public void setVisitedAt(Instant visitedAt) { this.visitedAt = visitedAt; }
    public String getAnonymousSessionId() { return anonymousSessionId; }
    public void setAnonymousSessionId(String anonymousSessionId) { this.anonymousSessionId = anonymousSessionId; }
}
