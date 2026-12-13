package com.ashrithlabs.appstore.application.dto;

import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Administrator application details")
public record AdminApplicationResponse(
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
        ApplicationStatus status,
        boolean featured,
        Integer featuredOrder,
        String githubRepositoryUrl,
        String githubOwner,
        String githubRepoName,
        String productionWebsiteUrl,
        boolean androidDownloadAvailable,
        boolean windowsDownloadAvailable,
        boolean otherDownloadAvailable,
        String currentPublishedVersion,
        UUID currentPublishedVersionId,
        String latestAvailableVersion,
        String releaseNotes,
        UUID lastSuccessfulDeploymentId,
        String lastDeployedCommitSha,
        Instant lastDeployedAt,
        String lastDeploymentUrl,
        String lastDeploymentStatus,
        long totalDownloads,
        long websiteVisits,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt,
        List<ScreenshotResponse> screenshots
) {}
