package com.ashrithlabs.appstore.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Recorded website visit click summary")
public record WebsiteVisitResponse(
        UUID applicationId,
        String slug,
        String productionWebsiteUrl,
        long websiteVisits
) {}
