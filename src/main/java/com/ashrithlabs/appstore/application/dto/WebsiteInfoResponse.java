package com.ashrithlabs.appstore.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Public website and production deployment details for an application")
public record WebsiteInfoResponse(
        UUID applicationId,
        String slug,
        String name,
        String productionWebsiteUrl,
        String lastDeploymentUrl,
        String lastDeploymentStatus,
        String lastDeployedCommitSha,
        Instant lastDeployedAt,
        long websiteVisits
) {}
