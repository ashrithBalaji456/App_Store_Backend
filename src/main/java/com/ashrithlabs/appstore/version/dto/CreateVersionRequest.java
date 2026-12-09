package com.ashrithlabs.appstore.version.dto;

import com.ashrithlabs.appstore.version.entity.VersionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

@Schema(description = "Create a new application version")
public record CreateVersionRequest(
        @NotBlank(message = "Version number is required")
        @Size(max = 100)
        @Schema(example = "1.0.0")
        String versionNumber,

        @Size(max = 200)
        @Schema(example = "Initial Public Release")
        String releaseName,

        String releaseNotes,

        Instant releaseDate,

        @Size(max = 100)
        String minimumSupportedVersion,

        VersionStatus status,

        @Size(max = 1024)
        String githubReleaseUrl,

        @Size(max = 150)
        String githubReleaseTag
) {}
