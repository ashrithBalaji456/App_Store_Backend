package com.ashrithlabs.appstore.application.dto;

import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Application screenshot details")
public record ScreenshotResponse(
        UUID id,
        UUID applicationId,
        String imageUrl,
        String caption,
        Platform platform,
        int displayOrder,
        Instant createdAt
) {}
