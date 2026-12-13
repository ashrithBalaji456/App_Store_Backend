package com.ashrithlabs.appstore.application.dto;

import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Public storefront application detail")
public record PublicApplicationDetailResponse(
        UUID id,
        String name,
        String slug,
        String shortDescription,
        String detailedDescription,
        String iconUrl,
        CategoryResponse category,
        Set<String> tags,
        Set<Platform> supportedPlatforms,
        ApplicationType applicationType,
        boolean featured,
        String githubRepositoryUrl,
        String productionWebsiteUrl,
        boolean androidDownloadAvailable,
        boolean windowsDownloadAvailable,
        boolean otherDownloadAvailable,
        String currentPublishedVersion,
        UUID currentPublishedVersionId,
        String releaseNotes,
        String lastDeployedCommitSha,
        Instant lastDeployedAt,
        String lastDeploymentUrl,
        String lastDeploymentStatus,
        long totalDownloads,
        long websiteVisits,
        Instant publishedAt,
        Instant updatedAt,
        List<ScreenshotResponse> screenshots
) {}
