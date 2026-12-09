package com.ashrithlabs.appstore.version.dto;

import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Application version details including downloadable assets")
public record VersionResponse(
        UUID id,
        UUID applicationId,
        String versionNumber,
        String releaseName,
        String releaseNotes,
        Instant releaseDate,
        String minimumSupportedVersion,
        VersionStatus status,
        boolean currentPublished,
        String githubReleaseUrl,
        String githubReleaseTag,
        UUID sourceVersionId,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt,
        List<AssetResponse> assets
) {}
