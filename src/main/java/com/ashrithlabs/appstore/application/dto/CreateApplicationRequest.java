package com.ashrithlabs.appstore.application.dto;

import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

@Schema(description = "Create a new application")
public record CreateApplicationRequest(
        @NotBlank(message = "Application name is required")
        @Size(max = 150)
        @Schema(example = "Pulse Notes")
        String name,

        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug must contain lowercase letters, numbers, and hyphens only")
        @Size(max = 160)
        @Schema(example = "pulse-notes")
        String slug,

        @Size(max = 300)
        String shortDescription,

        String detailedDescription,

        @Size(max = 1024)
        String iconUrl,

        UUID categoryId,

        Set<@Size(max = 80) String> tags,

        Set<Platform> supportedPlatforms,

        @NotNull(message = "Application type is required")
        ApplicationType applicationType,

        ApplicationStatus status,

        Boolean featured,

        Integer featuredOrder,

        @Size(max = 1024)
        String githubRepositoryUrl,

        @Size(max = 150)
        String githubOwner,

        @Size(max = 150)
        String githubRepoName,

        @Size(max = 1024)
        String productionWebsiteUrl,

        Boolean androidDownloadAvailable,
        Boolean windowsDownloadAvailable,
        Boolean otherDownloadAvailable,
        String releaseNotes
) {}
