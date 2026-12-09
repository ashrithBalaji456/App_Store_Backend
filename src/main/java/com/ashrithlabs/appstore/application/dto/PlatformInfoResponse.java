package com.ashrithlabs.appstore.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Configurable platform branding information")
public record PlatformInfoResponse(
        String platformName,
        String description
) {}
