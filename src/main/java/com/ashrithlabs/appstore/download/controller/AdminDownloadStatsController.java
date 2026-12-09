package com.ashrithlabs.appstore.download.controller;

import com.ashrithlabs.appstore.download.dto.DownloadDtos.DownloadStatsResponse;
import com.ashrithlabs.appstore.download.service.DownloadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Download Analytics", description = "Download statistics per application, version, and platform")
public class AdminDownloadStatsController {

    private final DownloadService downloadService;

    public AdminDownloadStatsController(DownloadService downloadService) {
        this.downloadService = downloadService;
    }

    @GetMapping("/downloads/stats")
    @Operation(summary = "Get platform-wide download statistics")
    public ResponseEntity<DownloadStatsResponse> getGlobalStats(
            @RequestParam(defaultValue = "20") int recentLimit
    ) {
        return ResponseEntity.ok(downloadService.getGlobalDownloadStats(recentLimit));
    }

    @GetMapping("/apps/{appId}/downloads/stats")
    @Operation(summary = "Get download statistics for an application")
    public ResponseEntity<DownloadStatsResponse> getAppStats(
            @PathVariable UUID appId,
            @RequestParam(defaultValue = "20") int recentLimit
    ) {
        return ResponseEntity.ok(downloadService.getApplicationDownloadStats(appId, recentLimit));
    }
}
