package com.ashrithlabs.appstore.download.controller;

import com.ashrithlabs.appstore.download.dto.DownloadDtos.DownloadLinkResponse;
import com.ashrithlabs.appstore.download.service.DownloadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public Storefront", description = "Public file download and tracking endpoints")
public class PublicDownloadController {

    private final DownloadService downloadService;

    public PublicDownloadController(DownloadService downloadService) {
        this.downloadService = downloadService;
    }

    @GetMapping("/assets/{assetId}/download")
    @Operation(
            summary = "Download a published asset by asset ID",
            description = "Records a privacy-safe download event and redirects (302) to the asset URL, or returns JSON metadata when redirect=false."
    )
    public ResponseEntity<?> downloadByAssetId(
            @PathVariable UUID assetId,
            @RequestParam(defaultValue = "true") boolean redirect,
            @RequestHeader(value = "X-Anonymous-Session", required = false) String anonymousSessionId
    ) {
        DownloadLinkResponse link = downloadService.recordAndResolveDownload(assetId, anonymousSessionId);
        return buildDownloadResponse(link, redirect);
    }

    @GetMapping("/apps/{slug}/versions/{versionId}/assets/{assetId}/download")
    @Operation(
            summary = "Download a published asset scoped to application slug and version ID",
            description = "Records a privacy-safe download event and redirects (302) to the asset URL, or returns JSON metadata when redirect=false."
    )
    public ResponseEntity<?> downloadScoped(
            @PathVariable String slug,
            @PathVariable UUID versionId,
            @PathVariable UUID assetId,
            @RequestParam(defaultValue = "true") boolean redirect,
            @RequestHeader(value = "X-Anonymous-Session", required = false) String anonymousSessionId
    ) {
        DownloadLinkResponse link = downloadService.recordAndResolveScopedDownload(
                slug, versionId, assetId, anonymousSessionId);
        return buildDownloadResponse(link, redirect);
    }

    private ResponseEntity<?> buildDownloadResponse(DownloadLinkResponse link, boolean redirect) {
        if (!redirect) {
            return ResponseEntity.ok(link);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(URI.create(link.downloadUrl()));
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }
}
