package com.ashrithlabs.appstore.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Administrator dashboard statistics")
public record DashboardStatsResponse(
        long totalApplications,
        long publishedApplications,
        long draftApplications,
        long archivedApplications,
        long totalVersions,
        long totalAssets,
        long totalDownloads,
        long totalWebsiteVisits,
        long totalCategories,
        long totalDeployments
) {}
