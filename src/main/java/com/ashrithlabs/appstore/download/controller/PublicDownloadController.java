package com.ashrithlabs.appstore.download.controller;

import com.ashrithlabs.appstore.download.dto.DownloadDtos.DownloadLinkResponse;
import com.ashrithlabs.appstore.download.service.AssetProxyStreamService;
import com.ashrithlabs.appstore.download.service.DownloadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public Storefront", description = "Public file download and tracking endpoints")
public class PublicDownloadController {

    private final DownloadService downloadService;
    private final AssetProxyStreamService assetProxyStreamService;

    public PublicDownloadController(
            DownloadService downloadService,
            AssetProxyStreamService assetProxyStreamService
    ) {
        this.downloadService = downloadService;
        this.assetProxyStreamService = assetProxyStreamService;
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

    @GetMapping("/assets/{assetId}/file")
    @Operation(
            summary = "Stream a published asset directly with a branded filename",
            description = "Records a privacy-safe download event and streams the file with HTTP Range resume support and branded Content-Disposition directly from the storefront API."
    )
    public ResponseEntity<StreamingResponseBody> streamByAssetId(
            @PathVariable UUID assetId,
            @RequestHeader(value = "X-Anonymous-Session", required = false) String anonymousSessionId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
            @RequestParam(value = "session", required = false) String querySessionId
    ) {
        String effectiveSession = resolveSessionId(anonymousSessionId, querySessionId);
        DownloadLinkResponse link = downloadService.resolveDownload(
                assetId, effectiveSession, shouldRecordDownload(rangeHeader));
        return assetProxyStreamService.streamAsset(link, rangeHeader);
    }

    @GetMapping("/apps/{slug}/versions/{versionId}/assets/{assetId}/file")
    @Operation(
            summary = "Stream a scoped published asset directly with a branded filename",
            description = "Records a privacy-safe download event and streams the file with HTTP Range resume support and branded Content-Disposition directly from the storefront API."
    )
    public ResponseEntity<StreamingResponseBody> streamScoped(
            @PathVariable String slug,
            @PathVariable UUID versionId,
            @PathVariable UUID assetId,
            @RequestHeader(value = "X-Anonymous-Session", required = false) String anonymousSessionId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
            @RequestParam(value = "session", required = false) String querySessionId
    ) {
        String effectiveSession = resolveSessionId(anonymousSessionId, querySessionId);
        DownloadLinkResponse link = downloadService.resolveScopedDownload(
                slug, versionId, assetId, effectiveSession, shouldRecordDownload(rangeHeader));
        return assetProxyStreamService.streamAsset(link, rangeHeader);
    }

    private boolean shouldRecordDownload(String rangeHeader) {
        if (rangeHeader == null || rangeHeader.isBlank()) {
            return true;
        }
        String normalized = rangeHeader.trim().toLowerCase();
        return normalized.startsWith("bytes=0-");
    }

    private String resolveSessionId(String headerSessionId, String querySessionId) {
        if (headerSessionId != null && !headerSessionId.isBlank()) {
            return headerSessionId;
        }
        return querySessionId;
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
