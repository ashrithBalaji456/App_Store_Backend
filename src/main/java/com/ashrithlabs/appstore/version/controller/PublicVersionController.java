package com.ashrithlabs.appstore.version.controller;

import com.ashrithlabs.appstore.version.dto.ReleaseNotesResponse;
import com.ashrithlabs.appstore.version.dto.VersionResponse;
import com.ashrithlabs.appstore.version.service.VersionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/public/apps/{slug}/versions")
@Tag(name = "Public Storefront", description = "Public version history and release notes")
public class PublicVersionController {

    private final VersionService versionService;

    public PublicVersionController(VersionService versionService) {
        this.versionService = versionService;
    }

    @GetMapping
    @Operation(summary = "Get published version history for an application")
    public ResponseEntity<List<VersionResponse>> listPublishedVersions(@PathVariable String slug) {
        return ResponseEntity.ok(versionService.listPublishedVersions(slug));
    }

    @GetMapping("/latest")
    @Operation(summary = "Get latest published version for an application")
    public ResponseEntity<VersionResponse> getLatestPublishedVersion(@PathVariable String slug) {
        return ResponseEntity.ok(versionService.getLatestPublishedVersion(slug));
    }

    @GetMapping("/{versionId}/release-notes")
    @Operation(summary = "Get release notes for a published version")
    public ResponseEntity<ReleaseNotesResponse> getReleaseNotes(
            @PathVariable String slug,
            @PathVariable UUID versionId
    ) {
        return ResponseEntity.ok(versionService.getPublishedReleaseNotes(slug, versionId));
    }
}
