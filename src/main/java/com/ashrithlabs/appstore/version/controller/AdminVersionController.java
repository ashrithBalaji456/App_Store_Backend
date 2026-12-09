package com.ashrithlabs.appstore.version.controller;

import com.ashrithlabs.appstore.version.dto.CreateVersionRequest;
import com.ashrithlabs.appstore.version.dto.RollbackRequest;
import com.ashrithlabs.appstore.version.dto.UpdateVersionRequest;
import com.ashrithlabs.appstore.version.dto.VersionResponse;
import com.ashrithlabs.appstore.version.service.VersionService;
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
@RequestMapping("/api/v1/admin/apps/{appId}/versions")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Versions", description = "Administrator version and release management")
public class AdminVersionController {

    private final VersionService versionService;

    public AdminVersionController(VersionService versionService) {
        this.versionService = versionService;
    }

    @GetMapping
    @Operation(summary = "List all versions for an application")
    public ResponseEntity<List<VersionResponse>> list(@PathVariable UUID appId) {
        return ResponseEntity.ok(versionService.listAdminVersions(appId));
    }

    @PostMapping
    @Operation(summary = "Create a new application version")
    public ResponseEntity<VersionResponse> create(
            @PathVariable UUID appId,
            @Valid @RequestBody CreateVersionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(versionService.createVersion(appId, request));
    }

    @GetMapping("/{versionId}")
    @Operation(summary = "Get version details")
    public ResponseEntity<VersionResponse> get(@PathVariable UUID appId, @PathVariable UUID versionId) {
        return ResponseEntity.ok(versionService.getAdminVersion(appId, versionId));
    }

    @PutMapping("/{versionId}")
    @Operation(summary = "Update an unpublished version")
    public ResponseEntity<VersionResponse> update(
            @PathVariable UUID appId,
            @PathVariable UUID versionId,
            @Valid @RequestBody UpdateVersionRequest request
    ) {
        return ResponseEntity.ok(versionService.updateVersion(appId, versionId, request));
    }

    @PostMapping("/{versionId}/publish")
    @Operation(summary = "Publish a version")
    public ResponseEntity<VersionResponse> publish(@PathVariable UUID appId, @PathVariable UUID versionId) {
        return ResponseEntity.ok(versionService.publishVersion(appId, versionId));
    }

    @PostMapping("/rollback")
    @Operation(summary = "Rollback to a previous version or clone an earlier build into a new version")
    public ResponseEntity<VersionResponse> rollback(
            @PathVariable UUID appId,
            @Valid @RequestBody RollbackRequest request
    ) {
        return ResponseEntity.ok(versionService.rollbackVersion(appId, request));
    }

    @DeleteMapping("/{versionId}")
    @Operation(summary = "Delete an unpublished version")
    public ResponseEntity<Void> delete(@PathVariable UUID appId, @PathVariable UUID versionId) {
        versionService.deleteVersion(appId, versionId);
        return ResponseEntity.noContent().build();
    }
}
