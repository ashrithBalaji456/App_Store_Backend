package com.ashrithlabs.appstore.version.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Version release notes payload")
public record ReleaseNotesResponse(
        UUID versionId,
        String versionNumber,
        String releaseName,
        String releaseNotes,
        Instant releaseDate,
        Instant publishedAt
) {}
