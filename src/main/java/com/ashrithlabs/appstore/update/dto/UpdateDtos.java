package com.ashrithlabs.appstore.update.dto;

import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class UpdateDtos {

    private UpdateDtos() {}

    @Schema(description = "Unified update information for an application (downloadable version + web deployment)")
    public record AppUpdateInfoResponse(
            UUID applicationId,
            String slug,
            String name,
            ApplicationType applicationType,
            String installedVersion,
            boolean installedVersionProvided,
            Boolean updateAvailable,
            String latestVersion,
            UUID latestVersionId,
            String minimumSupportedVersion,
            String releaseNotes,
            Instant publishedAt,
            List<AssetResponse> downloadAssets,
            WebDeploymentUpdateInfo webDeployment
    ) {}

    @Schema(description = "Web application production deployment status summary")
    public record WebDeploymentUpdateInfo(
            boolean live,
            String productionWebsiteUrl,
            String deploymentUrl,
            String deploymentStatus,
            String deployedCommitSha,
            Instant deployedAt
    ) {}

    @Schema(description = "Client-reported installed application versions for batch update checking")
    public record BatchUpdateCheckRequest(
            List<InstalledAppCheck> apps
    ) {}

    public record InstalledAppCheck(
            String slug,
            String installedVersion
    ) {}
}
