package com.ashrithlabs.appstore.application.service;

import com.ashrithlabs.appstore.application.dto.DashboardStatsResponse;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.repository.ApplicationCategoryRepository;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.deployment.repository.DeploymentRepository;
import com.ashrithlabs.appstore.version.repository.ApplicationVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardStatsService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationVersionRepository versionRepository;
    private final ApplicationAssetRepository assetRepository;
    private final ApplicationCategoryRepository categoryRepository;
    private final DeploymentRepository deploymentRepository;

    public DashboardStatsService(
            ApplicationRepository applicationRepository,
            ApplicationVersionRepository versionRepository,
            ApplicationAssetRepository assetRepository,
            ApplicationCategoryRepository categoryRepository,
            DeploymentRepository deploymentRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.versionRepository = versionRepository;
        this.assetRepository = assetRepository;
        this.categoryRepository = categoryRepository;
        this.deploymentRepository = deploymentRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        return new DashboardStatsResponse(
                applicationRepository.count(),
                applicationRepository.countByStatus(ApplicationStatus.PUBLISHED),
                applicationRepository.countByStatus(ApplicationStatus.DRAFT),
                applicationRepository.countByStatus(ApplicationStatus.ARCHIVED),
                versionRepository.count(),
                assetRepository.count(),
                applicationRepository.sumTotalDownloads(),
                applicationRepository.sumWebsiteVisits(),
                categoryRepository.count(),
                deploymentRepository.count()
        );
    }
}
