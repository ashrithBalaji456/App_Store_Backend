package com.ashrithlabs.appstore.update.service;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.asset.mapper.AssetMapper;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.common.validation.VersionValidator;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.ashrithlabs.appstore.update.dto.UpdateDtos.*;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import com.ashrithlabs.appstore.version.repository.ApplicationVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class UpdateDetectionService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationVersionRepository versionRepository;
    private final ApplicationAssetRepository assetRepository;
    private final ApplicationService applicationService;
    private final AssetMapper assetMapper;
    private final VersionValidator versionValidator;

    public UpdateDetectionService(
            ApplicationRepository applicationRepository,
            ApplicationVersionRepository versionRepository,
            ApplicationAssetRepository assetRepository,
            ApplicationService applicationService,
            AssetMapper assetMapper,
            VersionValidator versionValidator
    ) {
        this.applicationRepository = applicationRepository;
        this.versionRepository = versionRepository;
        this.assetRepository = assetRepository;
        this.applicationService = applicationService;
        this.assetMapper = assetMapper;
        this.versionValidator = versionValidator;
    }

    @Transactional(readOnly = true)
    public AppUpdateInfoResponse getUpdateInfoForApp(String slug, String installedVersion, Platform platform) {
        Application app = applicationService.findPublishedBySlug(slug);
        return buildUpdateInfo(app, installedVersion, platform);
    }

    @Transactional(readOnly = true)
    public List<AppUpdateInfoResponse> getUpdateInfoForAllPublishedApps(Platform platform) {
        List<Application> apps = applicationRepository.findByStatusOrderByPublishedAtDesc(ApplicationStatus.PUBLISHED);
        return apps.stream()
                .filter(app -> platform == null || app.getSupportedPlatforms().contains(platform))
                .map(app -> buildUpdateInfo(app, null, platform))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppUpdateInfoResponse> checkBatchUpdates(BatchUpdateCheckRequest request, Platform platform) {
        if (request == null || request.apps() == null || request.apps().isEmpty()) {
            return List.of();
        }
        List<AppUpdateInfoResponse> results = new ArrayList<>();
        for (InstalledAppCheck item : request.apps()) {
            if (item.slug() == null || item.slug().isBlank()) continue;
            applicationRepository.findBySlugAndStatus(item.slug().trim(), ApplicationStatus.PUBLISHED)
                    .ifPresent(app -> results.add(buildUpdateInfo(app, item.installedVersion(), platform)));
        }
        return results;
    }

    private AppUpdateInfoResponse buildUpdateInfo(Application app, String installedVersion, Platform platform) {
        Optional<ApplicationVersion> publishedVersion = resolvePublishedVersion(app);

        String latestVersion = publishedVersion.map(ApplicationVersion::getVersionNumber).orElse(null);
        UUID latestVersionId = publishedVersion.map(ApplicationVersion::getId).orElse(null);
        String minSupported = publishedVersion.map(ApplicationVersion::getMinimumSupportedVersion).orElse(null);
        String releaseNotes = publishedVersion.map(ApplicationVersion::getReleaseNotes).orElse(app.getReleaseNotes());

        List<AssetResponse> assets = publishedVersion
                .map(v -> assetRepository.findByVersionIdOrderByCreatedAtAsc(v.getId()).stream()
                        .filter(a -> platform == null || a.getPlatform() == platform)
                        .map(assetMapper::toResponse)
                        .toList())
                .orElse(List.of());

        boolean clientReported = installedVersion != null && !installedVersion.isBlank();
        Boolean updateAvailable = null;
        if (clientReported && latestVersion != null) {
            updateAvailable = versionValidator.isUpdateAvailable(installedVersion, latestVersion);
        }

        boolean live = DeploymentStatus.SUCCESS.name().equals(app.getLastDeploymentStatus());
        WebDeploymentUpdateInfo webDeployment = new WebDeploymentUpdateInfo(
                live,
                app.getProductionWebsiteUrl(),
                app.getLastDeploymentUrl(),
                app.getLastDeploymentStatus(),
                app.getLastDeployedCommitSha(),
                app.getLastDeployedAt()
        );

        return new AppUpdateInfoResponse(
                app.getId(),
                app.getSlug(),
                app.getName(),
                app.getApplicationType(),
                clientReported ? installedVersion.trim() : null,
                clientReported,
                updateAvailable,
                latestVersion,
                latestVersionId,
                minSupported,
                releaseNotes,
                publishedVersion.map(ApplicationVersion::getPublishedAt).orElse(app.getPublishedAt()),
                assets,
                webDeployment
        );
    }

    private Optional<ApplicationVersion> resolvePublishedVersion(Application app) {
        if (app.getCurrentPublishedVersionId() != null) {
            Optional<ApplicationVersion> current = versionRepository.findByIdAndApplicationId(
                    app.getCurrentPublishedVersionId(), app.getId());
            if (current.isPresent() && current.get().getStatus() == VersionStatus.PUBLISHED) {
                return current;
            }
        }
        return versionRepository.findFirstByApplicationIdAndStatusOrderByPublishedAtDescCreatedAtDesc(
                app.getId(), VersionStatus.PUBLISHED);
    }
}
