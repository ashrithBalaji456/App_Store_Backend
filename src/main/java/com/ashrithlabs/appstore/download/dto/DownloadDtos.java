package com.ashrithlabs.appstore.download.dto;

import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DownloadDtos {

    private DownloadDtos() {}

    @Schema(description = "Resolved download link response after recording download event")
    public record DownloadLinkResponse(
            UUID assetId,
            UUID applicationId,
            String applicationSlug,
            UUID versionId,
            String versionNumber,
            String fileName,
            AssetFileType fileType,
            Platform platform,
            Long fileSize,
            String sha256Checksum,
            String downloadUrl
    ) {}

    @Schema(description = "Download count aggregated by platform")
    public record PlatformDownloadCount(
            Platform platform,
            long count
    ) {}

    @Schema(description = "Download count aggregated by version")
    public record VersionDownloadCount(
            UUID versionId,
            String versionNumber,
            long count
    ) {}

    @Schema(description = "Recent download event summary (privacy-safe, no IP address)")
    public record RecentDownloadResponse(
            UUID id,
            UUID applicationId,
            String applicationSlug,
            UUID versionId,
            String versionNumber,
            UUID assetId,
            String fileName,
            Platform platform,
            Instant downloadedAt
    ) {}

    @Schema(description = "Application or platform download statistics")
    public record DownloadStatsResponse(
            UUID applicationId,
            long totalDownloads,
            List<PlatformDownloadCount> downloadsByPlatform,
            List<VersionDownloadCount> downloadsByVersion,
            List<RecentDownloadResponse> recentDownloads
    ) {}
}
