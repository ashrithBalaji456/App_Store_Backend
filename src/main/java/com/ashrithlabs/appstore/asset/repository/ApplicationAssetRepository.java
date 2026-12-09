package com.ashrithlabs.appstore.asset.repository;

import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.common.model.Platform;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationAssetRepository extends JpaRepository<ApplicationAsset, UUID> {
    List<ApplicationAsset> findByVersionIdOrderByCreatedAtAsc(UUID versionId);
    List<ApplicationAsset> findByVersionIdInOrderByCreatedAtAsc(Collection<UUID> versionIds);
    Optional<ApplicationAsset> findByIdAndVersionId(UUID id, UUID versionId);
    boolean existsByVersionIdAndPlatform(UUID versionId, Platform platform);

    @Query("SELECT a FROM ApplicationAsset a JOIN FETCH a.version v JOIN FETCH v.application app WHERE a.id = :assetId")
    Optional<ApplicationAsset> findByIdWithVersionAndApplication(@Param("assetId") UUID assetId);

    @Modifying
    @Query("UPDATE ApplicationAsset a SET a.downloadCount = a.downloadCount + 1 WHERE a.id = :id")
    int incrementDownloadCount(@Param("id") UUID id);
}
