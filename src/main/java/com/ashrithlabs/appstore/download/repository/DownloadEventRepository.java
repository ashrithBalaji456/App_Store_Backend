package com.ashrithlabs.appstore.download.repository;

import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.download.entity.DownloadEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DownloadEventRepository extends JpaRepository<DownloadEvent, UUID> {

    long countByApplicationId(UUID applicationId);

    @Query("SELECT d.platform AS platform, COUNT(d) AS count FROM DownloadEvent d WHERE d.application.id = :applicationId GROUP BY d.platform")
    List<PlatformCountProjection> countByApplicationIdGroupByPlatform(@Param("applicationId") UUID applicationId);

    @Query("SELECT d.platform AS platform, COUNT(d) AS count FROM DownloadEvent d GROUP BY d.platform")
    List<PlatformCountProjection> countAllGroupByPlatform();

    @Query("SELECT v.id AS versionId, v.versionNumber AS versionNumber, COUNT(d) AS count " +
            "FROM DownloadEvent d JOIN d.version v WHERE d.application.id = :applicationId GROUP BY v.id, v.versionNumber")
    List<VersionCountProjection> countByApplicationIdGroupByVersion(@Param("applicationId") UUID applicationId);

    @Query("SELECT d FROM DownloadEvent d JOIN FETCH d.application JOIN FETCH d.version JOIN FETCH d.asset ORDER BY d.downloadedAt DESC")
    List<DownloadEvent> findRecentDownloads(Pageable pageable);

    @Query("SELECT d FROM DownloadEvent d JOIN FETCH d.application JOIN FETCH d.version JOIN FETCH d.asset WHERE d.application.id = :applicationId ORDER BY d.downloadedAt DESC")
    List<DownloadEvent> findRecentDownloadsByApplication(@Param("applicationId") UUID applicationId, Pageable pageable);

    Page<DownloadEvent> findByApplicationIdOrderByDownloadedAtDesc(UUID applicationId, Pageable pageable);

    interface PlatformCountProjection {
        Platform getPlatform();
        long getCount();
    }

    interface VersionCountProjection {
        UUID getVersionId();
        String getVersionNumber();
        long getCount();
    }
}
