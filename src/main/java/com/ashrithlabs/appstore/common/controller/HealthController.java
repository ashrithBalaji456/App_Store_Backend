package com.ashrithlabs.appstore.common.controller;

import com.ashrithlabs.appstore.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Lightweight public health and uptime check endpoint suitable for load balancers and uptime monitors.
 */
@RestController
@Tag(name = "Health", description = "Public service health and uptime probe endpoints")
public class HealthController {

    private final AppProperties appProperties;

    public HealthController(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @RequestMapping(
            value = {"/", "/health", "/api/v1/health", "/api/v1/public/health"},
            method = {RequestMethod.GET, RequestMethod.HEAD}
    )
    @Operation(summary = "Check backend service status")
    public ResponseEntity<HealthStatusResponse> health() {
        return ResponseEntity.ok(new HealthStatusResponse(
                "UP",
                "app-store-backend",
                appProperties.getPlatform().getName(),
                Instant.now()
        ));
    }

    public record HealthStatusResponse(
            String status,
            String service,
            String platform,
            Instant timestamp
    ) {}
}
