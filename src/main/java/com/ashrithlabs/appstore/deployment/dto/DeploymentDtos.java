package com.ashrithlabs.appstore.deployment.dto;

import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class DeploymentDtos {

    private DeploymentDtos() {}

    @Schema(description = "Deployment record details")
    public record DeploymentResponse(
            UUID id,
            UUID applicationId,
            String applicationSlug,
            DeploymentProvider provider,
            DeploymentEnvironment environment,
            String commitSha,
            String branch,
            String deploymentUrl,
            DeploymentStatus status,
            Instant deployedAt,
            String providerDeploymentId,
            String metadata,
            Instant createdAt,
            Instant updatedAt
    ) {}

    @Schema(description = "Public latest production deployment status")
    public record PublicDeploymentStatusResponse(
            UUID applicationId,
            String applicationSlug,
            boolean live,
            DeploymentProvider provider,
            DeploymentEnvironment environment,
            DeploymentStatus status,
            String deploymentUrl,
            String productionWebsiteUrl,
            String commitSha,
            Instant deployedAt
    ) {}

    @Schema(description = "Manually record or update a deployment record")
    public record ManualDeploymentRequest(
            @NotNull(message = "Deployment provider is required")
            DeploymentProvider provider,

            @NotNull(message = "Deployment environment is required")
            DeploymentEnvironment environment,

            @NotNull(message = "Deployment status is required")
            DeploymentStatus status,

            @Size(max = 64)
            String commitSha,

            @Size(max = 150)
            String branch,

            @Size(max = 1024)
            String deploymentUrl,

            @Size(max = 255)
            String providerDeploymentId,

            Instant deployedAt,

            String metadata
    ) {}

    public record ParsedDeploymentWebhook(
            DeploymentProvider provider,
            String applicationSlug,
            String gitOwner,
            String gitRepoName,
            DeploymentEnvironment environment,
            DeploymentStatus status,
            String commitSha,
            String branch,
            String deploymentUrl,
            String providerDeploymentId,
            Instant deployedAt,
            String rawMetadata
    ) {}
}
