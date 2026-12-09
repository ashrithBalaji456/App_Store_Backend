package com.ashrithlabs.appstore.asset.dto;

import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import com.ashrithlabs.appstore.asset.entity.StorageProvider;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Downloadable asset metadata")
public record AssetResponse(
        UUID id,
        UUID versionId,
        String fileName,
        AssetFileType fileType,
        Platform platform,
        Long fileSize,
        String downloadUrl,
        StorageProvider storageProvider,
        String sha256Checksum,
        long downloadCount,
        Instant createdAt,
        Instant updatedAt
) {}
