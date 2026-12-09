package com.ashrithlabs.appstore.application.dto;

import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to add or update an application screenshot")
public record ScreenshotRequest(
        @NotBlank(message = "Image URL is required")
        @Size(max = 1024)
        String imageUrl,

        @Size(max = 255)
        String caption,

        Platform platform,

        Integer displayOrder
) {}
