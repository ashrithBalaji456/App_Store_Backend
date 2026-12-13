package com.ashrithlabs.appstore.application.dto;

import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Public storefront application summary")
public record PublicApplicationSummaryResponse(
        UUID id,
        String name,
        String slug,
        String shortDescription,
        String iconUrl,
        String categoryName,
        String categorySlug,
        Set<String> tags,
        Set<Platform> supportedPlatforms,
        ApplicationType applicationType,
        boolean featured,
        Integer featuredOrder,
        String productionWebsiteUrl,
        boolean androidDownloadAvailable,
        boolean windowsDownloadAvailable,
        boolean otherDownloadAvailable,
        String currentPublishedVersion,
        String lastDeploymentStatus,
        Instant lastDeployedAt,
        long totalDownloads,
        long websiteVisits,
        Instant publishedAt
) {}
