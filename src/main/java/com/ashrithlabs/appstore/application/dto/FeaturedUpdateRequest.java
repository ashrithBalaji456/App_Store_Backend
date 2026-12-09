package com.ashrithlabs.appstore.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Toggle featured status and ordering")
public record FeaturedUpdateRequest(
        boolean featured,
        Integer featuredOrder
) {}
