package com.ashrithlabs.appstore.update.controller;

import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.update.dto.UpdateDtos.AppUpdateInfoResponse;
import com.ashrithlabs.appstore.update.dto.UpdateDtos.BatchUpdateCheckRequest;
import com.ashrithlabs.appstore.update.service.UpdateDetectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public Storefront", description = "Unified update detection for downloadable and web applications")
public class PublicUpdateController {

    private final UpdateDetectionService updateDetectionService;

    public PublicUpdateController(UpdateDetectionService updateDetectionService) {
        this.updateDetectionService = updateDetectionService;
    }

    @GetMapping("/apps/{slug}/updates")
    @Operation(
            summary = "Check update information for a single published application",
            description = "Compares optional client-reported installedVersion against latest published version and returns web deployment status."
    )
    public ResponseEntity<AppUpdateInfoResponse> checkAppUpdate(
            @PathVariable String slug,
            @RequestParam(required = false) String installedVersion,
            @RequestParam(required = false) Platform platform
    ) {
        return ResponseEntity.ok(updateDetectionService.getUpdateInfoForApp(slug, installedVersion, platform));
    }

    @GetMapping("/updates")
    @Operation(summary = "Retrieve update and latest deployment info for all published applications")
    public ResponseEntity<List<AppUpdateInfoResponse>> listAllUpdates(
            @RequestParam(required = false) Platform platform
    ) {
        return ResponseEntity.ok(updateDetectionService.getUpdateInfoForAllPublishedApps(platform));
    }

    @PostMapping("/updates/check")
    @Operation(summary = "Batch update check for client-reported installed versions")
    public ResponseEntity<List<AppUpdateInfoResponse>> batchCheck(
            @RequestBody BatchUpdateCheckRequest request,
            @RequestParam(required = false) Platform platform
    ) {
        return ResponseEntity.ok(updateDetectionService.checkBatchUpdates(request, platform));
    }
}
