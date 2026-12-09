package com.ashrithlabs.appstore.asset.dto;

import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import com.ashrithlabs.appstore.asset.entity.StorageProvider;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Create or update a downloadable asset for a version")
public record AssetRequest(
        @NotBlank(message = "File name is required")
        @Size(max = 255)
        @Schema(example = "pulse-notes-v1.0.0.apk")
        String fileName,

        @NotNull(message = "File type is required")
        AssetFileType fileType,

        @NotNull(message = "Platform is required")
        Platform platform,

        @Min(value = 0, message = "File size must be non-negative")
        Long fileSize,

        @NotBlank(message = "Download URL is required")
        @Size(max = 2048)
        String downloadUrl,

        StorageProvider storageProvider,

        @Pattern(regexp = "^[a-fA-F0-9]{64}$", message = "SHA-256 checksum must be 64 hexadecimal characters")
        String sha256Checksum
) {}
