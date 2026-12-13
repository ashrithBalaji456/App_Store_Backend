package com.ashrithlabs.appstore.application.controller;

import com.ashrithlabs.appstore.application.dto.*;
import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationType;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.application.service.CategoryService;
import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public Storefront", description = "Public APIs for browsing published applications, categories, and screenshots")
public class PublicApplicationController {

    private final ApplicationService applicationService;
    private final CategoryService categoryService;
    private final AppProperties appProperties;

    public PublicApplicationController(
            ApplicationService applicationService,
            CategoryService categoryService,
            AppProperties appProperties
    ) {
        this.applicationService = applicationService;
        this.categoryService = categoryService;
        this.appProperties = appProperties;
    }

    @GetMapping("/platform")
    @Operation(summary = "Get platform configuration metadata")
    public ResponseEntity<PlatformInfoResponse> getPlatformInfo() {
        return ResponseEntity.ok(new PlatformInfoResponse(
                appProperties.getPlatform().getName(),
                appProperties.getPlatform().getDescription()
        ));
    }

    @GetMapping("/categories")
    @Operation(summary = "List application categories")
    public ResponseEntity<List<CategoryResponse>> listCategories() {
        return ResponseEntity.ok(categoryService.listAllCategories());
    }

    @GetMapping("/apps")
    @Operation(summary = "List, search, and filter published applications")
    public ResponseEntity<PageResponse<PublicApplicationSummaryResponse>> listApplications(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Platform platform,
            @RequestParam(required = false) ApplicationType type,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false, defaultValue = "publishedAt") String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(applicationService.listPublishedApplications(
                q, category, platform, type, featured, page, size, sortBy, sortDir));
    }

    @GetMapping("/apps/featured")
    @Operation(summary = "List featured published applications")
    public ResponseEntity<List<PublicApplicationSummaryResponse>> listFeatured() {
        return ResponseEntity.ok(applicationService.listFeaturedApplications());
    }

    @GetMapping("/apps/{slug}")
    @Operation(summary = "Get published application details by slug")
    public ResponseEntity<PublicApplicationDetailResponse> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(applicationService.getPublishedApplicationBySlug(slug));
    }

    @GetMapping("/apps/{slug}/screenshots")
    @Operation(summary = "Get screenshots for a published application")
    public ResponseEntity<List<ScreenshotResponse>> getScreenshots(@PathVariable String slug) {
        return ResponseEntity.ok(applicationService.getPublishedScreenshots(slug));
    }

    @GetMapping("/apps/{slug}/website")
    @Operation(summary = "Get website URL and production deployment info for a published application")
    public ResponseEntity<WebsiteInfoResponse> getWebsiteInfo(@PathVariable String slug) {
        Application app = applicationService.findPublishedBySlug(slug);
        return ResponseEntity.ok(new WebsiteInfoResponse(
                app.getId(),
                app.getSlug(),
                app.getName(),
                app.getProductionWebsiteUrl(),
                app.getLastDeploymentUrl(),
                app.getLastDeploymentStatus(),
                app.getLastDeployedCommitSha(),
                app.getLastDeployedAt(),
                app.getWebsiteVisits()
        ));
    }

    @PostMapping("/apps/{slug}/website/visit")
    @Operation(summary = "Record a website user visit click for a published application")
    public ResponseEntity<WebsiteVisitResponse> recordWebsiteVisit(
            @PathVariable String slug,
            @RequestHeader(value = "X-Anonymous-Session", required = false) String anonymousSessionId
    ) {
        return ResponseEntity.ok(applicationService.recordWebsiteVisit(slug, anonymousSessionId));
    }
}
