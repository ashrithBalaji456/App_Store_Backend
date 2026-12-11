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
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class DownloadService {

    private static final Pattern GENERIC_BUILD_FILE_PATTERN = Pattern.compile(
            "^(app(-(debug|release(-unsigned)?|universal|arm64-v8a|armeabi-v7a|x86_64))?|debug|release|setup|installer)(\\.[a-z0-9]{1,10})?$",
            Pattern.CASE_INSENSITIVE
    );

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
        return resolveDownload(assetId, anonymousSessionId, true);
    }

    @Transactional
    public DownloadLinkResponse resolveDownload(UUID assetId, String anonymousSessionId, boolean recordEvent) {
        ApplicationAsset asset = assetRepository.findByIdWithVersionAndApplication(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Downloadable asset not found"));
        return resolveAndMaybeRecord(asset, anonymousSessionId, recordEvent);
    }

    @Transactional
    public DownloadLinkResponse recordAndResolveScopedDownload(
            String slug,
            UUID versionId,
            UUID assetId,
            String anonymousSessionId
    ) {
        return resolveScopedDownload(slug, versionId, assetId, anonymousSessionId, true);
    }

    @Transactional
    public DownloadLinkResponse resolveScopedDownload(
            String slug,
            UUID versionId,
            UUID assetId,
            String anonymousSessionId,
            boolean recordEvent
    ) {
        ApplicationAsset asset = assetRepository.findByIdWithVersionAndApplication(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Downloadable asset not found"));

        ApplicationVersion version = asset.getVersion();
        Application app = version.getApplication();
        if (!app.getSlug().equals(slug) || !version.getId().equals(versionId)) {
            throw new ResourceNotFoundException("Downloadable asset not found for application/version");
        }
        return resolveAndMaybeRecord(asset, anonymousSessionId, recordEvent);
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

    private DownloadLinkResponse resolveAndMaybeRecord(
            ApplicationAsset asset,
            String anonymousSessionId,
            boolean recordEvent
    ) {
        ApplicationVersion version = asset.getVersion();
        Application app = version.getApplication();

        if (app.getStatus() != ApplicationStatus.PUBLISHED || version.getStatus() != VersionStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Asset is not publicly available for download");
        }

        if (recordEvent) {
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
        }

        return new DownloadLinkResponse(
                asset.getId(),
                app.getId(),
                app.getSlug(),
                version.getId(),
                version.getVersionNumber(),
                resolveDownloadFileName(app.getSlug(), version.getVersionNumber(), asset),
                asset.getFileType(),
                asset.getPlatform(),
                asset.getFileSize(),
                asset.getSha256Checksum(),
                asset.getDownloadUrl()
        );
    }

    /**
     * Replaces generic build artifact names (such as app-debug.apk) with an app- and
     * version-specific filename so users can distinguish downloaded installers on Android/Desktop.
     */
    public static String resolveDownloadFileName(
            String appSlug,
            String versionNumber,
            ApplicationAsset asset
    ) {
        String rawName = asset.getFileName() != null ? asset.getFileName().trim() : "";
        if (!rawName.isBlank() && !GENERIC_BUILD_FILE_PATTERN.matcher(rawName).matches()) {
            return rawName.replaceAll("[\\r\\n\"\\\\/]+", "-");
        }

        String ext = extractExtension(rawName);
        if (ext.isEmpty() && asset.getFileType() != null && asset.getFileType().name() != null) {
            ext = switch (asset.getFileType()) {
                case APK -> ".apk";
                case AAB -> ".aab";
                case EXE -> ".exe";
                case MSI -> ".msi";
                case ZIP -> ".zip";
                case DMG -> ".dmg";
                case DEB -> ".deb";
                case APPIMAGE -> ".AppImage";
                default -> ".bin";
            };
        }

        String safeSlug = (appSlug != null && !appSlug.isBlank() ? appSlug : "app")
                .replaceAll("[^a-zA-Z0-9._-]+", "-")
                .replaceAll("(^-+|-+$)", "");
        String cleanVer = (versionNumber != null ? versionNumber.trim() : "1.0.0")
                .replaceAll("^[vV]+", "")
                .replaceAll("[^a-zA-Z0-9._-]+", "-");

        return (safeSlug.isEmpty() ? "app" : safeSlug)
                + "-v" + (cleanVer.isEmpty() ? "1.0.0" : cleanVer)
                + ext;
    }

    private static String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        String ext = fileName.substring(dot).toLowerCase(Locale.ROOT);
        return ext.matches("^\\.[a-z0-9]{1,10}$") ? ext : "";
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
