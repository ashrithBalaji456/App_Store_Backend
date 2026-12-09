package com.ashrithlabs.appstore.application.controller;

import com.ashrithlabs.appstore.application.dto.*;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/apps")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Applications", description = "Administrator CRUD, publishing, featured, and screenshot management")
public class AdminApplicationController {

    private final ApplicationService applicationService;

    public AdminApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    @Operation(summary = "List all applications (including drafts and archived)")
    public ResponseEntity<PageResponse<AdminApplicationResponse>> listApplications(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Platform platform,
            @RequestParam(required = false) ApplicationType type,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false, defaultValue = "updatedAt") String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(applicationService.listAdminApplications(
                q, category, platform, type, status, featured, page, size, sortBy, sortDir));
    }

    @PostMapping
    @Operation(summary = "Create a new application")
    public ResponseEntity<AdminApplicationResponse> create(@Valid @RequestBody CreateApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.createApplication(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get application details by ID")
    public ResponseEntity<AdminApplicationResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(applicationService.getAdminApplication(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing application")
    public ResponseEntity<AdminApplicationResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateApplicationRequest request
    ) {
        return ResponseEntity.ok(applicationService.updateApplication(id, request));
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Publish an application to the public storefront")
    public ResponseEntity<AdminApplicationResponse> publish(@PathVariable UUID id) {
        return ResponseEntity.ok(applicationService.publishApplication(id));
    }

    @PostMapping("/{id}/unpublish")
    @Operation(summary = "Unpublish an application back to DRAFT")
    public ResponseEntity<AdminApplicationResponse> unpublish(@PathVariable UUID id) {
        return ResponseEntity.ok(applicationService.unpublishApplication(id));
    }

    @PostMapping("/{id}/archive")
    @Operation(summary = "Archive an application")
    public ResponseEntity<AdminApplicationResponse> archive(@PathVariable UUID id) {
        return ResponseEntity.ok(applicationService.archiveApplication(id));
    }

    @PatchMapping("/{id}/featured")
    @Operation(summary = "Update featured status and display ordering")
    public ResponseEntity<AdminApplicationResponse> updateFeatured(
            @PathVariable UUID id,
            @Valid @RequestBody FeaturedUpdateRequest request
    ) {
        return ResponseEntity.ok(applicationService.updateFeatured(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an application permanently")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        applicationService.deleteApplication(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{appId}/screenshots")
    @Operation(summary = "List screenshots for an application")
    public ResponseEntity<List<ScreenshotResponse>> listScreenshots(@PathVariable UUID appId) {
        return ResponseEntity.ok(applicationService.listAdminScreenshots(appId));
    }

    @PostMapping("/{appId}/screenshots")
    @Operation(summary = "Add a screenshot to an application")
    public ResponseEntity<ScreenshotResponse> addScreenshot(
            @PathVariable UUID appId,
            @Valid @RequestBody ScreenshotRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.addScreenshot(appId, request));
    }

    @PutMapping("/{appId}/screenshots/{screenshotId}")
    @Operation(summary = "Update an application screenshot")
    public ResponseEntity<ScreenshotResponse> updateScreenshot(
            @PathVariable UUID appId,
            @PathVariable UUID screenshotId,
            @Valid @RequestBody ScreenshotRequest request
    ) {
        return ResponseEntity.ok(applicationService.updateScreenshot(appId, screenshotId, request));
    }

    @DeleteMapping("/{appId}/screenshots/{screenshotId}")
    @Operation(summary = "Delete an application screenshot")
    public ResponseEntity<Void> deleteScreenshot(@PathVariable UUID appId, @PathVariable UUID screenshotId) {
        applicationService.deleteScreenshot(appId, screenshotId);
        return ResponseEntity.noContent().build();
    }
}
