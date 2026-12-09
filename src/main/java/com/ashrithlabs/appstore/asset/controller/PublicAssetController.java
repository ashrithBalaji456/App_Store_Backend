package com.ashrithlabs.appstore.asset.controller;

import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.asset.service.AssetService;
import com.ashrithlabs.appstore.common.model.Platform;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public/apps/{slug}")
@Tag(name = "Public Storefront", description = "Public downloadable assets listing")
public class PublicAssetController {

    private final AssetService assetService;

    public PublicAssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping("/assets")
    @Operation(summary = "List downloadable assets for the current published version")
    public ResponseEntity<List<AssetResponse>> listCurrentAssets(
            @PathVariable String slug,
            @RequestParam(required = false) Platform platform
    ) {
        return ResponseEntity.ok(assetService.listPublishedCurrentAssets(slug, platform));
    }

    @GetMapping("/versions/{versionId}/assets")
    @Operation(summary = "List downloadable assets for a specific published version")
    public ResponseEntity<List<AssetResponse>> listVersionAssets(
            @PathVariable String slug,
            @PathVariable UUID versionId,
            @RequestParam(required = false) Platform platform
    ) {
        return ResponseEntity.ok(assetService.listPublishedVersionAssets(slug, versionId, platform));
    }
}
