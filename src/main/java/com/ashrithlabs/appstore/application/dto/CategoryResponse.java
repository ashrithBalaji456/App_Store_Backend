package com.ashrithlabs.appstore.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Application category details")
public record CategoryResponse(
        UUID id,
        String name,
        String slug,
        String description,
        String iconName,
        int displayOrder,
        long publishedAppCount,
        Instant createdAt,
        Instant updatedAt
) {}
