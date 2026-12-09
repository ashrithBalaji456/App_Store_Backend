package com.ashrithlabs.appstore.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Standardized error response payload")
public record ApiErrorResponse(
        @Schema(description = "UTC timestamp when error occurred")
        Instant timestamp,
        @Schema(description = "HTTP status code", example = "400")
        int status,
        @Schema(description = "Short error label", example = "Bad Request")
        String error,
        @Schema(description = "Error code for programmatic handling", example = "VALIDATION_ERROR")
        String code,
        @Schema(description = "Human-readable error message")
        String message,
        @Schema(description = "Request path")
        String path,
        @Schema(description = "Field-level validation errors")
        List<FieldErrorDetail> fieldErrors
) {
    public record FieldErrorDetail(
            String field,
            String message
    ) {}
}
