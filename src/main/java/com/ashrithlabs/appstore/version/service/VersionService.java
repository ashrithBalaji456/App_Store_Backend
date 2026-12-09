package com.ashrithlabs.appstore.version.service;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.common.exception.DuplicateResourceException;
import com.ashrithlabs.appstore.common.exception.InvalidStateException;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.common.validation.VersionValidator;
import com.ashrithlabs.appstore.version.dto.*;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import com.ashrithlabs.appstore.version.mapper.VersionMapper;
import com.ashrithlabs.appstore.version.repository.ApplicationVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class VersionService {

    private final ApplicationVersionRepository versionRepository;
    private final ApplicationAssetRepository assetRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationService applicationService;
    private final VersionMapper versionMapper;
    private final VersionValidator versionValidator;
    private final UrlValidationService urlValidationService;

    public VersionService(
            ApplicationVersionRepository versionRepository,
            ApplicationAssetRepository assetRepository,
            ApplicationRepository applicationRepository,
            ApplicationService applicationService,
            VersionMapper versionMapper,
            VersionValidator versionValidator,
            UrlValidationService urlValidationService
    ) {
        this.versionRepository = versionRepository;
        this.assetRepository = assetRepository;
        this.applicationRepository = applicationRepository;
        this.applicationService = applicationService;
        this.versionMapper = versionMapper;
        this.versionValidator = versionValidator;
        this.urlValidationService = urlValidationService;
    }

    @Transactional(readOnly = true)
    public List<VersionResponse> listAdminVersions(UUID applicationId) {
        applicationService.findById(applicationId);
        List<ApplicationVersion> versions = versionRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId);
        return mapVersionsWithAssets(versions);
    }

    @Transactional(readOnly = true)
    public VersionResponse getAdminVersion(UUID applicationId, UUID versionId) {
        ApplicationVersion version = findVersion(applicationId, versionId);
        List<ApplicationAsset> assets = assetRepository.findByVersionIdOrderByCreatedAtAsc(version.getId());
        return versionMapper.toResponse(version, assets);
    }

    @Transactional(readOnly = true)
    public List<VersionResponse> listPublishedVersions(String slug) {
        Application app = applicationService.findPublishedBySlug(slug);
        List<ApplicationVersion> versions = versionRepository
                .findByApplicationIdAndStatusOrderByPublishedAtDescCreatedAtDesc(app.getId(), VersionStatus.PUBLISHED);
        return mapVersionsWithAssets(versions);
    }

    @Transactional(readOnly = true)
    public VersionResponse getLatestPublishedVersion(String slug) {
        Application app = applicationService.findPublishedBySlug(slug);
        ApplicationVersion version = resolveCurrentPublishedVersionEntity(app);
        List<ApplicationAsset> assets = assetRepository.findByVersionIdOrderByCreatedAtAsc(version.getId());
        return versionMapper.toResponse(version, assets);
    }

    @Transactional(readOnly = true)
    public ReleaseNotesResponse getPublishedReleaseNotes(String slug, UUID versionId) {
        Application app = applicationService.findPublishedBySlug(slug);
        ApplicationVersion version = findVersion(app.getId(), versionId);
        if (version.getStatus() != VersionStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Published version not found");
        }
        return versionMapper.toReleaseNotesResponse(version);
    }

    @Transactional
    public VersionResponse createVersion(UUID applicationId, CreateVersionRequest request) {
        Application app = applicationService.findById(applicationId);
        String normalizedVersion = versionValidator.validateAndNormalize(request.versionNumber());

        if (versionRepository.existsByApplicationIdAndVersionNumber(applicationId, normalizedVersion)) {
            throw new DuplicateResourceException(
                    "Version '" + normalizedVersion + "' already exists for this application");
        }

        VersionStatus requestedStatus = request.status() != null ? request.status() : VersionStatus.DRAFT;
        if (requestedStatus == VersionStatus.ARCHIVED) {
            throw new BadRequestException("Cannot create a new version directly in ARCHIVED status");
        }

        ApplicationVersion version = new ApplicationVersion();
        version.setApplication(app);
        version.setVersionNumber(normalizedVersion);
        version.setReleaseName(request.releaseName());
        version.setReleaseNotes(request.releaseNotes());
        version.setReleaseDate(request.releaseDate() != null ? request.releaseDate() : Instant.now());
        version.setMinimumSupportedVersion(
                request.minimumSupportedVersion() != null && !request.minimumSupportedVersion().isBlank()
                        ? versionValidator.validateAndNormalize(request.minimumSupportedVersion())
                        : null
        );
        version.setGithubReleaseUrl(urlValidationService.validateOptionalExternalUrl(request.githubReleaseUrl(), "githubReleaseUrl"));
        version.setGithubReleaseTag(request.githubReleaseTag());
        version.setStatus(requestedStatus);

        ApplicationVersion saved = versionRepository.save(version);
        app.setLatestAvailableVersion(saved.getVersionNumber());
        applicationRepository.save(app);

        if (requestedStatus == VersionStatus.PUBLISHED) {
            return publishVersionInternal(app, saved);
        }

        return versionMapper.toResponse(saved, List.of());
    }

    @Transactional
    public VersionResponse updateVersion(UUID applicationId, UUID versionId, UpdateVersionRequest request) {
        Application app = applicationService.findById(applicationId);
        ApplicationVersion version = findVersion(applicationId, versionId);

        if (version.getStatus() == VersionStatus.PUBLISHED) {
            throw new InvalidStateException(
                    "Published version records cannot be silently overwritten. Create a new version or roll back instead.");
        }

        if (request.versionNumber() != null && !request.versionNumber().isBlank()) {
            String normalized = versionValidator.validateAndNormalize(request.versionNumber());
            if (!normalized.equals(version.getVersionNumber())
                    && versionRepository.existsByApplicationIdAndVersionNumber(applicationId, normalized)) {
                throw new DuplicateResourceException(
                        "Version '" + normalized + "' already exists for this application");
            }
            version.setVersionNumber(normalized);
        }

        if (request.releaseName() != null) {
            version.setReleaseName(request.releaseName());
        }
        if (request.releaseNotes() != null) {
            version.setReleaseNotes(request.releaseNotes());
        }
        if (request.releaseDate() != null) {
            version.setReleaseDate(request.releaseDate());
        }
        if (request.minimumSupportedVersion() != null) {
            version.setMinimumSupportedVersion(
                    request.minimumSupportedVersion().isBlank()
                            ? null
                            : versionValidator.validateAndNormalize(request.minimumSupportedVersion())
            );
        }
        if (request.githubReleaseUrl() != null) {
            version.setGithubReleaseUrl(
                    urlValidationService.validateOptionalExternalUrl(request.githubReleaseUrl(), "githubReleaseUrl"));
        }
        if (request.githubReleaseTag() != null) {
            version.setGithubReleaseTag(request.githubReleaseTag());
        }

        ApplicationVersion saved = versionRepository.save(version);
        app.setLatestAvailableVersion(saved.getVersionNumber());
        applicationRepository.save(app);

        List<ApplicationAsset> assets = assetRepository.findByVersionIdOrderByCreatedAtAsc(saved.getId());
        return versionMapper.toResponse(saved, assets);
    }

    @Transactional
    public VersionResponse publishVersion(UUID applicationId, UUID versionId) {
        Application app = applicationService.findById(applicationId);
        ApplicationVersion version = findVersion(applicationId, versionId);
        if (version.getStatus() == VersionStatus.ARCHIVED) {
            throw new InvalidStateException("Archived version cannot be published");
        }
        return publishVersionInternal(app, version);
    }

    @Transactional
    public VersionResponse rollbackVersion(UUID applicationId, RollbackRequest request) {
        Application app = applicationService.findById(applicationId);
        ApplicationVersion target = findVersion(applicationId, request.targetVersionId());

        if (request.newVersionNumber() == null || request.newVersionNumber().isBlank()) {
            if (target.getStatus() != VersionStatus.PUBLISHED) {
                throw new InvalidStateException(
                        "Direct rollback requires a previously published version, or provide newVersionNumber to clone an earlier build.");
            }
            return publishVersionInternal(app, target);
        }

        String newVersionNumber = versionValidator.validateAndNormalize(request.newVersionNumber());
        if (versionRepository.existsByApplicationIdAndVersionNumber(applicationId, newVersionNumber)) {
            throw new DuplicateResourceException("Version '" + newVersionNumber + "' already exists for this application");
        }

        ApplicationVersion cloned = new ApplicationVersion();
        cloned.setApplication(app);
        cloned.setVersionNumber(newVersionNumber);
        cloned.setReleaseName(request.releaseName() != null ? request.releaseName() : "Rollback to " + target.getVersionNumber());
        cloned.setReleaseNotes(request.releaseNotes() != null ? request.releaseNotes() : target.getReleaseNotes());
        cloned.setReleaseDate(Instant.now());
        cloned.setMinimumSupportedVersion(target.getMinimumSupportedVersion());
        cloned.setSourceVersionId(target.getId());
        cloned.setStatus(VersionStatus.DRAFT);

        ApplicationVersion savedCloned = versionRepository.save(cloned);

        List<ApplicationAsset> sourceAssets = assetRepository.findByVersionIdOrderByCreatedAtAsc(target.getId());
        for (ApplicationAsset src : sourceAssets) {
            ApplicationAsset copy = new ApplicationAsset();
            copy.setVersion(savedCloned);
            copy.setFileName(src.getFileName());
            copy.setFileType(src.getFileType());
            copy.setPlatform(src.getPlatform());
            copy.setFileSize(src.getFileSize());
            copy.setDownloadUrl(src.getDownloadUrl());
            copy.setStorageProvider(src.getStorageProvider());
            copy.setSha256Checksum(src.getSha256Checksum());
            assetRepository.save(copy);
        }

        app.setLatestAvailableVersion(savedCloned.getVersionNumber());
        applicationRepository.save(app);

        boolean publish = request.publishImmediately() == null || request.publishImmediately();
        if (publish) {
            return publishVersionInternal(app, savedCloned);
        }

        List<ApplicationAsset> copiedAssets = assetRepository.findByVersionIdOrderByCreatedAtAsc(savedCloned.getId());
        return versionMapper.toResponse(savedCloned, copiedAssets);
    }

    @Transactional
    public void deleteVersion(UUID applicationId, UUID versionId) {
        Application app = applicationService.findById(applicationId);
        ApplicationVersion version = findVersion(applicationId, versionId);
        if (version.getStatus() == VersionStatus.PUBLISHED) {
            throw new InvalidStateException("Published versions cannot be deleted. Archive or roll back instead.");
        }
        versionRepository.delete(version);

        if (version.getVersionNumber().equals(app.getLatestAvailableVersion())) {
            List<ApplicationVersion> remaining = versionRepository.findByApplicationIdOrderByCreatedAtDesc(applicationId);
            app.setLatestAvailableVersion(remaining.isEmpty() ? null : remaining.get(0).getVersionNumber());
            applicationRepository.save(app);
        }
    }

    public ApplicationVersion findVersion(UUID applicationId, UUID versionId) {
        return versionRepository.findByIdAndApplicationId(versionId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Version not found for application"));
    }

    public ApplicationVersion resolveCurrentPublishedVersionEntity(Application app) {
        if (app.getCurrentPublishedVersionId() != null) {
            Optional<ApplicationVersion> current = versionRepository.findByIdAndApplicationId(
                    app.getCurrentPublishedVersionId(), app.getId());
            if (current.isPresent() && current.get().getStatus() == VersionStatus.PUBLISHED) {
                return current.get();
            }
        }
        return versionRepository
                .findFirstByApplicationIdAndStatusOrderByPublishedAtDescCreatedAtDesc(app.getId(), VersionStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("No published version available for application: " + app.getSlug()));
    }

    private VersionResponse publishVersionInternal(Application app, ApplicationVersion version) {
        Instant now = Instant.now();
        version.setStatus(VersionStatus.PUBLISHED);
        if (version.getPublishedAt() == null) {
            version.setPublishedAt(now);
        }
        if (version.getReleaseDate() == null) {
            version.setReleaseDate(now);
        }
        ApplicationVersion savedVersion = versionRepository.save(version);

        app.setCurrentPublishedVersion(savedVersion.getVersionNumber());
        app.setCurrentPublishedVersionId(savedVersion.getId());
        if (savedVersion.getReleaseNotes() != null) {
            app.setReleaseNotes(savedVersion.getReleaseNotes());
        }
        if (app.getLatestAvailableVersion() == null) {
            app.setLatestAvailableVersion(savedVersion.getVersionNumber());
        }
        applicationRepository.save(app);
        applicationService.refreshDownloadAvailabilityFromVersion(app, savedVersion.getId());

        List<ApplicationAsset> assets = assetRepository.findByVersionIdOrderByCreatedAtAsc(savedVersion.getId());
        return versionMapper.toResponse(savedVersion, assets);
    }

    private List<VersionResponse> mapVersionsWithAssets(List<ApplicationVersion> versions) {
        if (versions.isEmpty()) {
            return List.of();
        }
        List<UUID> versionIds = versions.stream().map(ApplicationVersion::getId).toList();
        Map<UUID, List<ApplicationAsset>> assetsByVersion = assetRepository
                .findByVersionIdInOrderByCreatedAtAsc(versionIds)
                .stream()
                .collect(Collectors.groupingBy(a -> a.getVersion().getId()));

        return versions.stream()
                .map(v -> versionMapper.toResponse(v, assetsByVersion.getOrDefault(v.getId(), List.of())))
                .toList();
    }
}
