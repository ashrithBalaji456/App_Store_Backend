package com.ashrithlabs.appstore.download.service;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.download.dto.DownloadDtos.*;
import com.ashrithlabs.appstore.download.entity.DownloadEvent;
import com.ashrithlabs.appstore.download.repository.DownloadEventRepository;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class DownloadService {

    private final ApplicationAssetRepository assetRepository;
    private final ApplicationRepository applicationRepository;
    private final DownloadEventRepository downloadEventRepository;
    private final ApplicationService applicationService;

    public DownloadService(
            ApplicationAssetRepository assetRepository,
            ApplicationRepository applicationRepository,
            DownloadEventRepository downloadEventRepository,
            ApplicationService applicationService
    ) {
        this.assetRepository = assetRepository;
        this.applicationRepository = applicationRepository;
        this.downloadEventRepository = downloadEventRepository;
        this.applicationService = applicationService;
    }

    @Transactional
    public DownloadLinkResponse recordAndResolveDownload(UUID assetId, String anonymousSessionId) {
        ApplicationAsset asset = assetRepository.findByIdWithVersionAndApplication(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Downloadable asset not found"));
        return recordDownloadInternal(asset, anonymousSessionId);
    }

    @Transactional
    public DownloadLinkResponse recordAndResolveScopedDownload(
            String slug,
            UUID versionId,
            UUID assetId,
            String anonymousSessionId
    ) {
        ApplicationAsset asset = assetRepository.findByIdWithVersionAndApplication(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Downloadable asset not found"));

        ApplicationVersion version = asset.getVersion();
        Application app = version.getApplication();
        if (!app.getSlug().equals(slug) || !version.getId().equals(versionId)) {
            throw new ResourceNotFoundException("Downloadable asset not found for application/version");
        }
        return recordDownloadInternal(asset, anonymousSessionId);
    }

    @Transactional(readOnly = true)
    public DownloadStatsResponse getApplicationDownloadStats(UUID applicationId, int recentLimit) {
        Application app = applicationService.findById(applicationId);
        int safeLimit = Math.max(1, Math.min(recentLimit, 100));

        List<PlatformDownloadCount> byPlatform = downloadEventRepository
                .countByApplicationIdGroupByPlatform(applicationId).stream()
                .map(p -> new PlatformDownloadCount(p.getPlatform(), p.getCount()))
                .toList();

        List<VersionDownloadCount> byVersion = downloadEventRepository
                .countByApplicationIdGroupByVersion(applicationId).stream()
                .map(v -> new VersionDownloadCount(v.getVersionId(), v.getVersionNumber(), v.getCount()))
                .toList();

        List<RecentDownloadResponse> recent = downloadEventRepository
                .findRecentDownloadsByApplication(applicationId, PageRequest.of(0, safeLimit)).stream()
                .map(this::toRecentResponse)
                .toList();

        return new DownloadStatsResponse(
                app.getId(),
                app.getTotalDownloads(),
                byPlatform,
                byVersion,
                recent
        );
    }

    @Transactional(readOnly = true)
    public DownloadStatsResponse getGlobalDownloadStats(int recentLimit) {
        int safeLimit = Math.max(1, Math.min(recentLimit, 100));
        long total = applicationRepository.sumTotalDownloads();

        List<PlatformDownloadCount> byPlatform = downloadEventRepository
                .countAllGroupByPlatform().stream()
                .map(p -> new PlatformDownloadCount(p.getPlatform(), p.getCount()))
                .toList();

        List<RecentDownloadResponse> recent = downloadEventRepository
                .findRecentDownloads(PageRequest.of(0, safeLimit)).stream()
                .map(this::toRecentResponse)
                .toList();

        return new DownloadStatsResponse(null, total, byPlatform, List.of(), recent);
    }

    private DownloadLinkResponse recordDownloadInternal(ApplicationAsset asset, String anonymousSessionId) {
        ApplicationVersion version = asset.getVersion();
        Application app = version.getApplication();

        if (app.getStatus() != ApplicationStatus.PUBLISHED || version.getStatus() != VersionStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Asset is not publicly available for download");
        }

        DownloadEvent event = new DownloadEvent();
        event.setApplication(app);
        event.setVersion(version);
        event.setAsset(asset);
        event.setPlatform(asset.getPlatform());
        event.setDownloadedAt(Instant.now());
        event.setAnonymousSessionId(sanitizeSessionId(anonymousSessionId));
        downloadEventRepository.save(event);

        assetRepository.incrementDownloadCount(asset.getId());
        applicationRepository.incrementTotalDownloads(app.getId());

        return new DownloadLinkResponse(
                asset.getId(),
                app.getId(),
                app.getSlug(),
                version.getId(),
                version.getVersionNumber(),
                asset.getFileName(),
                asset.getFileType(),
                asset.getPlatform(),
                asset.getFileSize(),
                asset.getSha256Checksum(),
                asset.getDownloadUrl()
        );
    }

    private String sanitizeSessionId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.length() > 128 ? trimmed.substring(0, 128) : trimmed;
    }

    private RecentDownloadResponse toRecentResponse(DownloadEvent event) {
        return new RecentDownloadResponse(
                event.getId(),
                event.getApplication().getId(),
                event.getApplication().getSlug(),
                event.getVersion().getId(),
                event.getVersion().getVersionNumber(),
                event.getAsset().getId(),
                event.getAsset().getFileName(),
                event.getPlatform(),
                event.getDownloadedAt()
        );
    }
}
