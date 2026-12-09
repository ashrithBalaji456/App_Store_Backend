package com.ashrithlabs.appstore.version.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Rollback request to republish a prior version or create a new version pointing to an earlier build")
public record RollbackRequest(
        @NotNull(message = "Target version ID is required")
        UUID targetVersionId,

        @Size(max = 100)
        @Schema(description = "Optional new version number if cloning an earlier build into a new release")
        String newVersionNumber,

        @Size(max = 200)
        String releaseName,

        String releaseNotes,

        Boolean publishImmediately
) {}
