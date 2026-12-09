package com.ashrithlabs.appstore.version.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.Instant;

@Schema(description = "Update an unpublished application version")
public record UpdateVersionRequest(
        @Size(max = 100)
        String versionNumber,

        @Size(max = 200)
        String releaseName,

        String releaseNotes,

        Instant releaseDate,

        @Size(max = 100)
        String minimumSupportedVersion,

        @Size(max = 1024)
        String githubReleaseUrl,

        @Size(max = 150)
        String githubReleaseTag
) {}
