package com.ashrithlabs.appstore.application.mapper;

import com.ashrithlabs.appstore.application.dto.*;
import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationCategory;
import com.ashrithlabs.appstore.application.entity.ApplicationScreenshot;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Component
public class ApplicationMapper {

    public CategoryResponse toCategoryResponse(ApplicationCategory category, long publishedAppCount) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getIconName(),
                category.getDisplayOrder(),
                publishedAppCount,
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }

    public ScreenshotResponse toScreenshotResponse(ApplicationScreenshot screenshot) {
        return new ScreenshotResponse(
                screenshot.getId(),
                screenshot.getApplication().getId(),
                screenshot.getImageUrl(),
                screenshot.getCaption(),
                screenshot.getPlatform(),
                screenshot.getDisplayOrder(),
                screenshot.getCreatedAt()
        );
    }

    public PublicApplicationSummaryResponse toPublicSummary(Application app) {
        return new PublicApplicationSummaryResponse(
                app.getId(),
                app.getName(),
                app.getSlug(),
                app.getShortDescription(),
                app.getIconUrl(),
                app.getCategory() != null ? app.getCategory().getName() : null,
                app.getCategory() != null ? app.getCategory().getSlug() : null,
                new TreeSet<>(app.getTags()),
                Set.copyOf(app.getSupportedPlatforms()),
                app.getApplicationType(),
                app.isFeatured(),
                app.getFeaturedOrder(),
                app.getProductionWebsiteUrl(),
                app.isAndroidDownloadAvailable(),
                app.isWindowsDownloadAvailable(),
                app.isOtherDownloadAvailable(),
                app.getCurrentPublishedVersion(),
                app.getLastDeploymentStatus(),
                app.getLastDeployedAt(),
                app.getTotalDownloads(),
                app.getWebsiteVisits(),
                app.getPublishedAt()
        );
    }

    public PublicApplicationDetailResponse toPublicDetail(Application app, List<ApplicationScreenshot> screenshots) {
        List<ScreenshotResponse> screenshotResponses = screenshots.stream()
                .sorted(Comparator.comparingInt(ApplicationScreenshot::getDisplayOrder))
                .map(this::toScreenshotResponse)
                .toList();

        return new PublicApplicationDetailResponse(
                app.getId(),
                app.getName(),
                app.getSlug(),
                app.getShortDescription(),
                app.getDetailedDescription(),
                app.getIconUrl(),
                app.getCategory() != null ? toCategoryResponse(app.getCategory(), 0L) : null,
                new TreeSet<>(app.getTags()),
                Set.copyOf(app.getSupportedPlatforms()),
                app.getApplicationType(),
                app.isFeatured(),
                app.getGithubRepositoryUrl(),
                app.getProductionWebsiteUrl(),
                app.isAndroidDownloadAvailable(),
                app.isWindowsDownloadAvailable(),
                app.isOtherDownloadAvailable(),
                app.getCurrentPublishedVersion(),
                app.getCurrentPublishedVersionId(),
                app.getReleaseNotes(),
                app.getLastDeployedCommitSha(),
                app.getLastDeployedAt(),
                app.getLastDeploymentUrl(),
                app.getLastDeploymentStatus(),
                app.getTotalDownloads(),
                app.getWebsiteVisits(),
                app.getPublishedAt(),
                app.getUpdatedAt(),
                screenshotResponses
        );
    }

    public AdminApplicationResponse toAdminResponse(Application app, List<ApplicationScreenshot> screenshots) {
        List<ScreenshotResponse> screenshotResponses = screenshots.stream()
                .sorted(Comparator.comparingInt(ApplicationScreenshot::getDisplayOrder))
                .map(this::toScreenshotResponse)
                .toList();

        return new AdminApplicationResponse(
                app.getId(),
                app.getName(),
                app.getSlug(),
                app.getShortDescription(),
                app.getDetailedDescription(),
                app.getIconUrl(),
                app.getCategory() != null ? toCategoryResponse(app.getCategory(), 0L) : null,
                new TreeSet<>(app.getTags()),
                Set.copyOf(app.getSupportedPlatforms()),
                app.getApplicationType(),
                app.getStatus(),
                app.isFeatured(),
                app.getFeaturedOrder(),
                app.getGithubRepositoryUrl(),
                app.getGithubOwner(),
                app.getGithubRepoName(),
                app.getProductionWebsiteUrl(),
                app.isAndroidDownloadAvailable(),
                app.isWindowsDownloadAvailable(),
                app.isOtherDownloadAvailable(),
                app.getCurrentPublishedVersion(),
                app.getCurrentPublishedVersionId(),
                app.getLatestAvailableVersion(),
                app.getReleaseNotes(),
                app.getLastSuccessfulDeploymentId(),
                app.getLastDeployedCommitSha(),
                app.getLastDeployedAt(),
                app.getLastDeploymentUrl(),
                app.getLastDeploymentStatus(),
                app.getTotalDownloads(),
                app.getWebsiteVisits(),
                app.getCreatedAt(),
                app.getUpdatedAt(),
                app.getPublishedAt(),
                screenshotResponses
        );
    }
}
