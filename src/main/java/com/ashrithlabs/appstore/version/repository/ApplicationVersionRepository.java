package com.ashrithlabs.appstore.version.repository;

import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationVersionRepository extends JpaRepository<ApplicationVersion, UUID> {
    List<ApplicationVersion> findByApplicationIdOrderByCreatedAtDesc(UUID applicationId);
    List<ApplicationVersion> findByApplicationIdAndStatusOrderByPublishedAtDescCreatedAtDesc(UUID applicationId, VersionStatus status);
    Optional<ApplicationVersion> findByIdAndApplicationId(UUID id, UUID applicationId);
    Optional<ApplicationVersion> findByApplicationIdAndVersionNumber(UUID applicationId, String versionNumber);
    boolean existsByApplicationIdAndVersionNumber(UUID applicationId, String versionNumber);
    Optional<ApplicationVersion> findFirstByApplicationIdAndStatusOrderByPublishedAtDescCreatedAtDesc(UUID applicationId, VersionStatus status);
    Optional<ApplicationVersion> findByApplicationIdAndGithubReleaseTag(UUID applicationId, String githubReleaseTag);
}
