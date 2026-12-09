package com.ashrithlabs.appstore.asset.service;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.asset.dto.AssetRequest;
import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.entity.StorageProvider;
import com.ashrithlabs.appstore.asset.mapper.AssetMapper;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.common.exception.InvalidStateException;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import com.ashrithlabs.appstore.version.service.VersionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AssetService {

    private final ApplicationAssetRepository assetRepository;
    private final VersionService versionService;
    private final ApplicationService applicationService;
    private final AssetMapper assetMapper;
    private final UrlValidationService urlValidationService;

    public AssetService(
            ApplicationAssetRepository assetRepository,
            VersionService versionService,
            ApplicationService applicationService,
            AssetMapper assetMapper,
            UrlValidationService urlValidationService
    ) {
        this.assetRepository = assetRepository;
        this.versionService = versionService;
        this.applicationService = applicationService;
        this.assetMapper = assetMapper;
        this.urlValidationService = urlValidationService;
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> listAdminAssets(UUID applicationId, UUID versionId) {
        versionService.findVersion(applicationId, versionId);
        return assetRepository.findByVersionIdOrderByCreatedAtAsc(versionId).stream()
                .map(assetMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> listPublishedCurrentAssets(String slug, Platform platformFilter) {
        Application app = applicationService.findPublishedBySlug(slug);
        ApplicationVersion latest = versionService.resolveCurrentPublishedVersionEntity(app);
        return assetRepository.findByVersionIdOrderByCreatedAtAsc(latest.getId()).stream()
                .filter(a -> platformFilter == null || a.getPlatform() == platformFilter)
                .map(assetMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> listPublishedVersionAssets(String slug, UUID versionId, Platform platformFilter) {
        Application app = applicationService.findPublishedBySlug(slug);
        ApplicationVersion version = versionService.findVersion(app.getId(), versionId);
        if (version.getStatus() != VersionStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Published version not found");
        }
        return assetRepository.findByVersionIdOrderByCreatedAtAsc(version.getId()).stream()
                .filter(a -> platformFilter == null || a.getPlatform() == platformFilter)
                .map(assetMapper::toResponse)
                .toList();
    }

    @Transactional
    public AssetResponse addAsset(UUID applicationId, UUID versionId, AssetRequest request) {
        ApplicationVersion version = versionService.findVersion(applicationId, versionId);
        if (version.getStatus() == VersionStatus.PUBLISHED) {
            throw new InvalidStateException("Cannot add assets to an already published version. Create a new version instead.");
        }

        String validUrl = urlValidationService.validateExternalUrl(request.downloadUrl(), "downloadUrl");
        ApplicationAsset asset = new ApplicationAsset();
        asset.setVersion(version);
        applyAssetFields(asset, request, validUrl);

        return assetMapper.toResponse(assetRepository.save(asset));
    }

    @Transactional
    public AssetResponse updateAsset(UUID applicationId, UUID versionId, UUID assetId, AssetRequest request) {
        ApplicationVersion version = versionService.findVersion(applicationId, versionId);
        if (version.getStatus() == VersionStatus.PUBLISHED) {
            throw new InvalidStateException("Cannot modify assets of an already published version.");
        }
        ApplicationAsset asset = assetRepository.findByIdAndVersionId(assetId, versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found for version"));

        String validUrl = urlValidationService.validateExternalUrl(request.downloadUrl(), "downloadUrl");
        applyAssetFields(asset, request, validUrl);

        return assetMapper.toResponse(assetRepository.save(asset));
    }

    @Transactional
    public void deleteAsset(UUID applicationId, UUID versionId, UUID assetId) {
        ApplicationVersion version = versionService.findVersion(applicationId, versionId);
        if (version.getStatus() == VersionStatus.PUBLISHED) {
            throw new InvalidStateException("Cannot delete assets of an already published version.");
        }
        ApplicationAsset asset = assetRepository.findByIdAndVersionId(assetId, versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found for version"));
        assetRepository.delete(asset);
    }

    private void applyAssetFields(ApplicationAsset asset, AssetRequest request, String validUrl) {
        asset.setFileName(request.fileName().trim());
        asset.setFileType(request.fileType());
        asset.setPlatform(request.platform());
        asset.setFileSize(request.fileSize());
        asset.setDownloadUrl(validUrl);
        asset.setStorageProvider(request.storageProvider() != null
                ? request.storageProvider()
                : StorageProvider.EXTERNAL_URL);
        asset.setSha256Checksum(request.sha256Checksum() != null && !request.sha256Checksum().isBlank()
                ? request.sha256Checksum().trim().toLowerCase(Locale.ROOT)
                : null);
    }
}
