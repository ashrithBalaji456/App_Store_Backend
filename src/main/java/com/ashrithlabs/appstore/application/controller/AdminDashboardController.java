package com.ashrithlabs.appstore.application.controller;

import com.ashrithlabs.appstore.application.dto.DashboardStatsResponse;
import com.ashrithlabs.appstore.application.service.DashboardStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Dashboard", description = "Platform overview statistics for administrators")
public class AdminDashboardController {

    private final DashboardStatsService dashboardStatsService;

    public AdminDashboardController(DashboardStatsService dashboardStatsService) {
        this.dashboardStatsService = dashboardStatsService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Get platform dashboard statistics")
    public ResponseEntity<DashboardStatsResponse> getStats() {
        return ResponseEntity.ok(dashboardStatsService.getStats());
    }
}
