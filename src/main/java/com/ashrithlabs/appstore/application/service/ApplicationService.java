package com.ashrithlabs.appstore.application.service;

import com.ashrithlabs.appstore.application.dto.*;
import com.ashrithlabs.appstore.application.entity.*;
import com.ashrithlabs.appstore.application.mapper.ApplicationMapper;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.repository.ApplicationScreenshotRepository;
import com.ashrithlabs.appstore.application.repository.ApplicationSpecifications;
import com.ashrithlabs.appstore.application.repository.WebsiteVisitEventRepository;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.common.exception.DuplicateResourceException;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.common.validation.PaginationUtils;
import com.ashrithlabs.appstore.common.validation.SlugUtils;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.webhook.repository.WebhookEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.util.*;

@Service
public class ApplicationService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "name", "createdAt", "updatedAt", "publishedAt", "totalDownloads", "websiteVisits", "featuredOrder"
    );

    private final ApplicationRepository applicationRepository;
    private final ApplicationScreenshotRepository screenshotRepository;
    private final WebsiteVisitEventRepository websiteVisitEventRepository;
    private final ApplicationAssetRepository assetRepository;
    private final CategoryService categoryService;
    private final ApplicationMapper applicationMapper;
    private final UrlValidationService urlValidationService;
    private final PaginationUtils paginationUtils;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationScreenshotRepository screenshotRepository,
            WebsiteVisitEventRepository websiteVisitEventRepository,
            ApplicationAssetRepository assetRepository,
            CategoryService categoryService,
            ApplicationMapper applicationMapper,
            UrlValidationService urlValidationService,
            PaginationUtils paginationUtils
    ) {
        this.applicationRepository = applicationRepository;
        this.screenshotRepository = screenshotRepository;
        this.websiteVisitEventRepository = websiteVisitEventRepository;
        this.assetRepository = assetRepository;
        this.categoryService = categoryService;
        this.applicationMapper = applicationMapper;
        this.urlValidationService = urlValidationService;
        this.paginationUtils = paginationUtils;
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicApplicationSummaryResponse> listPublishedApplications(
            String query,
            String categorySlug,
            Platform platform,
            ApplicationType type,
            Boolean featured,
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        Pageable pageable = paginationUtils.createPageable(page, size, sortBy, sortDir, ALLOWED_SORT_FIELDS, "publishedAt");
        Specification<Application> spec = ApplicationSpecifications.filter(
                query, categorySlug, platform, type, ApplicationStatus.PUBLISHED, featured);
        Page<PublicApplicationSummaryResponse> result = applicationRepository.findAll(spec, pageable)
                .map(applicationMapper::toPublicSummary);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<PublicApplicationSummaryResponse> listFeaturedApplications() {
        return applicationRepository.findByStatusAndFeaturedTrueOrderByFeaturedOrderAscPublishedAtDesc(ApplicationStatus.PUBLISHED)
                .stream()
                .map(applicationMapper::toPublicSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicApplicationDetailResponse getPublishedApplicationBySlug(String slug) {
        Application app = findPublishedBySlug(slug);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(app.getId());
        return applicationMapper.toPublicDetail(app, screenshots);
    }

    @Transactional(readOnly = true)
    public List<ScreenshotResponse> getPublishedScreenshots(String slug) {
        Application app = findPublishedBySlug(slug);
        return screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(app.getId())
                .stream()
                .map(applicationMapper::toScreenshotResponse)
                .toList();
    }

    @Transactional
    public WebsiteVisitResponse recordWebsiteVisit(String slug, String anonymousSessionId) {
        Application app = findPublishedBySlug(slug);
        String targetUrl = firstNonBlank(app.getProductionWebsiteUrl(), app.getLastDeploymentUrl());
        if (targetUrl == null) {
            throw new ResourceNotFoundException("No website URL configured for application: " + slug);
        }

        WebsiteVisitEvent event = new WebsiteVisitEvent();
        event.setApplication(app);
        event.setVisitedAt(Instant.now());
        if (anonymousSessionId != null && !anonymousSessionId.isBlank()) {
            String trimmed = anonymousSessionId.trim();
            event.setAnonymousSessionId(trimmed.length() > 128 ? trimmed.substring(0, 128) : trimmed);
        }
        websiteVisitEventRepository.save(event);

        applicationRepository.incrementWebsiteVisits(app.getId());
        long updatedVisits = app.getWebsiteVisits() + 1L;
        app.setWebsiteVisits(updatedVisits);

        return new WebsiteVisitResponse(app.getId(), app.getSlug(), targetUrl, updatedVisits);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminApplicationResponse> listAdminApplications(
            String query,
            String categorySlug,
            Platform platform,
            ApplicationType type,
            ApplicationStatus status,
            Boolean featured,
            Integer page,
            Integer size,
            String sortBy,
            String sortDir
    ) {
        Pageable pageable = paginationUtils.createPageable(page, size, sortBy, sortDir, ALLOWED_SORT_FIELDS, "updatedAt");
        Specification<Application> spec = ApplicationSpecifications.filter(query, categorySlug, platform, type, status, featured);
        Page<AdminApplicationResponse> result = applicationRepository.findAll(spec, pageable)
                .map(app -> applicationMapper.toAdminResponse(app, List.of()));
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public AdminApplicationResponse getAdminApplication(UUID id) {
        Application app = findById(id);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(app.getId());
        return applicationMapper.toAdminResponse(app, screenshots);
    }

    @Transactional
    public AdminApplicationResponse createApplication(CreateApplicationRequest request) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (applicationRepository.existsBySlug(slug)) {
            throw new DuplicateResourceException("Application with slug '" + slug + "' already exists");
        }

        Application app = new Application();
        app.setName(name);
        app.setSlug(slug);
        applyFields(
                app,
                request.shortDescription(),
                request.detailedDescription(),
                request.iconUrl(),
                request.categoryId(),
                request.tags(),
                request.supportedPlatforms(),
                request.applicationType(),
                request.featured(),
                request.featuredOrder(),
                request.githubRepositoryUrl(),
                request.githubOwner(),
                request.githubRepoName(),
                request.productionWebsiteUrl(),
                request.androidDownloadAvailable(),
                request.windowsDownloadAvailable(),
                request.otherDownloadAvailable(),
                request.releaseNotes()
        );

        ApplicationStatus initialStatus = request.status() != null ? request.status() : ApplicationStatus.DRAFT;
        app.setStatus(initialStatus);
        if (initialStatus == ApplicationStatus.PUBLISHED) {
            app.setPublishedAt(Instant.now());
        }

        Application saved = applicationRepository.save(app);
        return applicationMapper.toAdminResponse(saved, List.of());
    }

    @Transactional
    public AdminApplicationResponse updateApplication(UUID id, UpdateApplicationRequest request) {
        Application app = findById(id);
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (applicationRepository.existsBySlugAndIdNot(slug, id)) {
            throw new DuplicateResourceException("Application with slug '" + slug + "' already exists");
        }

        app.setName(name);
        app.setSlug(slug);
        applyFields(
                app,
                request.shortDescription(),
                request.detailedDescription(),
                request.iconUrl(),
                request.categoryId(),
                request.tags(),
                request.supportedPlatforms(),
                request.applicationType(),
                request.featured(),
                request.featuredOrder(),
                request.githubRepositoryUrl(),
                request.githubOwner(),
                request.githubRepoName(),
                request.productionWebsiteUrl(),
                request.androidDownloadAvailable(),
                request.windowsDownloadAvailable(),
                request.otherDownloadAvailable(),
                request.releaseNotes()
        );

        Application saved = applicationRepository.save(app);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(saved.getId());
        return applicationMapper.toAdminResponse(saved, screenshots);
    }

    @Transactional
    public AdminApplicationResponse publishApplication(UUID id) {
        Application app = findById(id);
        app.setStatus(ApplicationStatus.PUBLISHED);
        if (app.getPublishedAt() == null) {
            app.setPublishedAt(Instant.now());
        }
        Application saved = applicationRepository.save(app);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(saved.getId());
        return applicationMapper.toAdminResponse(saved, screenshots);
    }

    @Transactional
    public AdminApplicationResponse unpublishApplication(UUID id) {
        Application app = findById(id);
        app.setStatus(ApplicationStatus.DRAFT);
        Application saved = applicationRepository.save(app);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(saved.getId());
        return applicationMapper.toAdminResponse(saved, screenshots);
    }

    @Transactional
    public AdminApplicationResponse archiveApplication(UUID id) {
        Application app = findById(id);
        app.setStatus(ApplicationStatus.ARCHIVED);
        app.setFeatured(false);
        Application saved = applicationRepository.save(app);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(saved.getId());
        return applicationMapper.toAdminResponse(saved, screenshots);
    }

    @Transactional
    public AdminApplicationResponse updateFeatured(UUID id, FeaturedUpdateRequest request) {
        Application app = findById(id);
        app.setFeatured(request.featured());
        app.setFeaturedOrder(request.featured() ? request.featuredOrder() : null);
        Application saved = applicationRepository.save(app);
        List<ApplicationScreenshot> screenshots = screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(saved.getId());
        return applicationMapper.toAdminResponse(saved, screenshots);
    }

    @Transactional
    public void deleteApplication(UUID id) {
        Application app = findById(id);
        applicationRepository.delete(app);
    }

    @Transactional
    public ScreenshotResponse addScreenshot(UUID applicationId, ScreenshotRequest request) {
        Application app = findById(applicationId);
        String validUrl = urlValidationService.validateExternalUrl(request.imageUrl(), "imageUrl");

        ApplicationScreenshot screenshot = new ApplicationScreenshot();
        screenshot.setApplication(app);
        screenshot.setImageUrl(validUrl);
        screenshot.setCaption(request.caption());
        screenshot.setPlatform(request.platform());
        screenshot.setDisplayOrder(request.displayOrder() != null ? request.displayOrder() : 0);

        return applicationMapper.toScreenshotResponse(screenshotRepository.save(screenshot));
    }

    @Transactional
    public ScreenshotResponse updateScreenshot(UUID applicationId, UUID screenshotId, ScreenshotRequest request) {
        findById(applicationId);
        ApplicationScreenshot screenshot = screenshotRepository.findByIdAndApplicationId(screenshotId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Screenshot not found"));

        screenshot.setImageUrl(urlValidationService.validateExternalUrl(request.imageUrl(), "imageUrl"));
        screenshot.setCaption(request.caption());
        screenshot.setPlatform(request.platform());
        if (request.displayOrder() != null) {
            screenshot.setDisplayOrder(request.displayOrder());
        }
        return applicationMapper.toScreenshotResponse(screenshotRepository.save(screenshot));
    }

    @Transactional
    public void deleteScreenshot(UUID applicationId, UUID screenshotId) {
        findById(applicationId);
        ApplicationScreenshot screenshot = screenshotRepository.findByIdAndApplicationId(screenshotId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Screenshot not found"));
        screenshotRepository.delete(screenshot);
    }

    @Transactional(readOnly = true)
    public List<ScreenshotResponse> listAdminScreenshots(UUID applicationId) {
        findById(applicationId);
        return screenshotRepository.findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(applicationId)
                .stream()
                .map(applicationMapper::toScreenshotResponse)
                .toList();
    }

    @Transactional
    public void refreshDownloadAvailabilityFromVersion(Application app, UUID publishedVersionId) {
        if (publishedVersionId == null) {
            return;
        }
        List<ApplicationAsset> assets = assetRepository.findByVersionIdOrderByCreatedAtAsc(publishedVersionId);
        boolean android = false;
        boolean windows = false;
        boolean other = false;
        for (ApplicationAsset asset : assets) {
            if (asset.getPlatform() == Platform.ANDROID) {
                android = true;
            } else if (asset.getPlatform() == Platform.WINDOWS) {
                windows = true;
            } else {
                other = true;
            }
        }
        app.setAndroidDownloadAvailable(android);
        app.setWindowsDownloadAvailable(windows);
        app.setOtherDownloadAvailable(other);
        applicationRepository.save(app);
    }

    public Application findById(UUID id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));
    }

    public Application findPublishedBySlug(String slug) {
        return applicationRepository.findBySlugAndStatus(slug, ApplicationStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published application not found with slug: " + slug));
    }

    private void applyFields(
            Application app,
            String shortDescription,
            String detailedDescription,
            String iconUrl,
            UUID categoryId,
            Set<String> tags,
            Set<Platform> supportedPlatforms,
            ApplicationType applicationType,
            Boolean featured,
            Integer featuredOrder,
            String githubRepositoryUrl,
            String githubOwner,
            String githubRepoName,
            String productionWebsiteUrl,
            Boolean androidDownloadAvailable,
            Boolean windowsDownloadAvailable,
            Boolean otherDownloadAvailable,
            String releaseNotes
    ) {
        app.setShortDescription(shortDescription);
        app.setDetailedDescription(detailedDescription);
        app.setIconUrl(urlValidationService.validateOptionalExternalUrl(iconUrl, "iconUrl"));
        app.setCategory(categoryId != null ? categoryService.findCategoryById(categoryId) : null);

        app.getTags().clear();
        if (tags != null) {
            tags.stream()
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(app.getTags()::add);
        }

        app.getSupportedPlatforms().clear();
        if (supportedPlatforms != null) {
            app.getSupportedPlatforms().addAll(supportedPlatforms);
        }

        app.setApplicationType(applicationType);
        if (featured != null) {
            app.setFeatured(featured);
        }
        app.setFeaturedOrder(app.isFeatured() ? featuredOrder : null);

        String validGithubUrl = urlValidationService.validateOptionalExternalUrl(githubRepositoryUrl, "githubRepositoryUrl");
        app.setGithubRepositoryUrl(validGithubUrl);
        String[] parsedOwnerRepo = parseGitHubOwnerAndRepo(validGithubUrl);
        app.setGithubOwner(firstNonBlank(githubOwner, parsedOwnerRepo != null ? parsedOwnerRepo[0] : null));
        app.setGithubRepoName(firstNonBlank(githubRepoName, parsedOwnerRepo != null ? parsedOwnerRepo[1] : null));

        app.setProductionWebsiteUrl(urlValidationService.validateOptionalExternalUrl(productionWebsiteUrl, "productionWebsiteUrl"));

        if (androidDownloadAvailable != null) {
            app.setAndroidDownloadAvailable(androidDownloadAvailable);
        }
        if (windowsDownloadAvailable != null) {
            app.setWindowsDownloadAvailable(windowsDownloadAvailable);
        }
        if (otherDownloadAvailable != null) {
            app.setOtherDownloadAvailable(otherDownloadAvailable);
        }
        app.setReleaseNotes(releaseNotes);
    }

    private String resolveSlug(String requestedSlug, String name) {
        String slug = (requestedSlug != null && !requestedSlug.isBlank())
                ? requestedSlug.trim().toLowerCase(Locale.ROOT)
                : SlugUtils.slugify(name);
        if (slug.isBlank()) {
            throw new BadRequestException("A valid application slug could not be generated");
        }
        return slug;
    }

    private String[] parseGitHubOwnerAndRepo(String repoUrl) {
        if (repoUrl == null || repoUrl.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(repoUrl);
            String host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.ROOT) : "";
            if (!host.endsWith("github.com")) {
                return null;
            }
            String path = uri.getPath();
            if (path == null) return null;
            String[] segments = path.replaceAll("^/+|/+$", "").split("/");
            if (segments.length >= 2) {
                String owner = segments[0];
                String repo = segments[1].endsWith(".git")
                        ? segments[1].substring(0, segments[1].length() - 4)
                        : segments[1];
                return new String[]{owner, repo};
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        return fallback;
    }
}
