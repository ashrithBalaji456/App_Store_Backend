package com.ashrithlabs.appstore.asset.controller;

import com.ashrithlabs.appstore.asset.dto.AssetRequest;
import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.asset.service.AssetService;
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
@RequestMapping("/api/v1/admin/apps/{appId}/versions/{versionId}/assets")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Assets", description = "Administrator downloadable asset management")
public class AdminAssetController {

    private final AssetService assetService;

    public AdminAssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @Operation(summary = "List assets for a version")
    public ResponseEntity<List<AssetResponse>> list(@PathVariable UUID appId, @PathVariable UUID versionId) {
        return ResponseEntity.ok(assetService.listAdminAssets(appId, versionId));
    }

    @PostMapping
    @Operation(summary = "Add a downloadable asset to an unpublished version")
    public ResponseEntity<AssetResponse> create(
            @PathVariable UUID appId,
            @PathVariable UUID versionId,
            @Valid @RequestBody AssetRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.addAsset(appId, versionId, request));
    }

    @PutMapping("/{assetId}")
    @Operation(summary = "Update an asset on an unpublished version")
    public ResponseEntity<AssetResponse> update(
            @PathVariable UUID appId,
            @PathVariable UUID versionId,
            @PathVariable UUID assetId,
            @Valid @RequestBody AssetRequest request
    ) {
        return ResponseEntity.ok(assetService.updateAsset(appId, versionId, assetId, request));
    }

    @DeleteMapping("/{assetId}")
    @Operation(summary = "Delete an asset from an unpublished version")
    public ResponseEntity<Void> delete(
            @PathVariable UUID appId,
            @PathVariable UUID versionId,
            @PathVariable UUID assetId
    ) {
        assetService.deleteAsset(appId, versionId, assetId);
        return ResponseEntity.noContent().build();
    }
}
