package com.ashrithlabs.appstore.deployment.service;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.common.validation.PaginationUtils;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.*;
import com.ashrithlabs.appstore.deployment.entity.Deployment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.ashrithlabs.appstore.deployment.mapper.DeploymentMapper;
import com.ashrithlabs.appstore.deployment.provider.DeploymentWebhookParser;
import com.ashrithlabs.appstore.deployment.repository.DeploymentRepository;
import com.ashrithlabs.appstore.github.entity.GitHubRepository;
import com.ashrithlabs.appstore.github.repository.GitHubRepositoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeploymentService {

    private final DeploymentRepository deploymentRepository;
    private final ApplicationRepository applicationRepository;
    private final GitHubRepositoryRepository githubRepositoryRepository;
    private final ApplicationService applicationService;
    private final DeploymentMapper deploymentMapper;
    private final UrlValidationService urlValidationService;
    private final PaginationUtils paginationUtils;
    private final Map<DeploymentProvider, DeploymentWebhookParser> parsers;

    public DeploymentService(
            DeploymentRepository deploymentRepository,
            ApplicationRepository applicationRepository,
            GitHubRepositoryRepository githubRepositoryRepository,
            ApplicationService applicationService,
            DeploymentMapper deploymentMapper,
            UrlValidationService urlValidationService,
            PaginationUtils paginationUtils,
            List<DeploymentWebhookParser> parserList
    ) {
        this.deploymentRepository = deploymentRepository;
        this.applicationRepository = applicationRepository;
        this.githubRepositoryRepository = githubRepositoryRepository;
        this.applicationService = applicationService;
        this.deploymentMapper = deploymentMapper;
        this.urlValidationService = urlValidationService;
        this.paginationUtils = paginationUtils;
        this.parsers = parserList.stream().collect(Collectors.toMap(
                DeploymentWebhookParser::supportedProvider,
                Function.identity()
        ));
    }

    @Transactional
    public DeploymentResponse recordManualDeployment(UUID applicationId, ManualDeploymentRequest request) {
        Application app = applicationService.findById(applicationId);
        return saveOrUpdateDeployment(
                app,
                request.provider(),
                request.environment(),
                request.status(),
                request.commitSha(),
                request.branch(),
                request.deploymentUrl(),
                request.providerDeploymentId(),
                request.deployedAt() != null ? request.deployedAt() : Instant.now(),
                request.metadata()
        );
    }

    @Transactional
    public DeploymentResponse updateDeploymentStatus(UUID deploymentId, DeploymentStatus status, String deploymentUrl) {
        Deployment deployment = deploymentRepository.findById(deploymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Deployment not found"));
        deployment.setStatus(status);
        if (deploymentUrl != null && !deploymentUrl.isBlank()) {
            deployment.setDeploymentUrl(urlValidationService.validateExternalUrl(deploymentUrl, "deploymentUrl"));
        }
        deployment.setDeployedAt(Instant.now());
        Deployment saved = deploymentRepository.save(deployment);
        syncApplicationDeploymentSnapshotIfSuccessfulProduction(saved.getApplication(), saved);
        return deploymentMapper.toResponse(saved);
    }

    @Transactional
    public Optional<UUID> processDeploymentWebhook(DeploymentProvider provider, JsonNode payload, String rawPayload) {
        DeploymentWebhookParser parser = parsers.get(provider);
        if (parser == null) {
            throw new BadRequestException("Unsupported deployment provider: " + provider);
        }
        ParsedDeploymentWebhook parsed = parser.parse(payload, rawPayload);
        Optional<Application> targetApp = resolveTargetApplication(parsed);
        if (targetApp.isEmpty()) {
            return Optional.empty();
        }
        Application app = targetApp.get();
        saveOrUpdateDeployment(
                app,
                parsed.provider(),
                parsed.environment(),
                parsed.status(),
                parsed.commitSha(),
                parsed.branch(),
                parsed.deploymentUrl(),
                parsed.providerDeploymentId(),
                parsed.deployedAt() != null ? parsed.deployedAt() : Instant.now(),
                parsed.rawMetadata()
        );
        return Optional.of(app.getId());
    }

    @Transactional(readOnly = true)
    public PageResponse<DeploymentResponse> listApplicationDeployments(UUID applicationId, Integer page, Integer size) {
        applicationService.findById(applicationId);
        Pageable pageable = paginationUtils.createPageable(page, size, "deployedAt", "desc", Set.of("deployedAt"), "deployedAt");
        Page<DeploymentResponse> result = deploymentRepository.findByApplicationIdOrderByDeployedAtDesc(applicationId, pageable)
                .map(deploymentMapper::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<DeploymentResponse> listAllDeployments(Integer page, Integer size) {
        Pageable pageable = paginationUtils.createPageable(page, size, "deployedAt", "desc", Set.of("deployedAt"), "deployedAt");
        Page<DeploymentResponse> result = deploymentRepository.findAllByOrderByDeployedAtDesc(pageable)
                .map(deploymentMapper::toResponse);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PublicDeploymentStatusResponse getPublicDeploymentStatus(String slug) {
        Application app = applicationService.findPublishedBySlug(slug);
        Optional<Deployment> latestSuccessfulProd = deploymentRepository
                .findFirstByApplicationIdAndEnvironmentAndStatusOrderByDeployedAtDesc(
                        app.getId(), DeploymentEnvironment.PRODUCTION, DeploymentStatus.SUCCESS);

        if (latestSuccessfulProd.isPresent()) {
            Deployment d = latestSuccessfulProd.get();
            return new PublicDeploymentStatusResponse(
                    app.getId(),
                    app.getSlug(),
                    true,
                    d.getProvider(),
                    d.getEnvironment(),
                    d.getStatus(),
                    d.getDeploymentUrl(),
                    app.getProductionWebsiteUrl(),
                    d.getCommitSha(),
                    d.getDeployedAt()
            );
        }

        Optional<Deployment> latestProdAttempt = deploymentRepository
                .findFirstByApplicationIdAndEnvironmentOrderByDeployedAtDesc(app.getId(), DeploymentEnvironment.PRODUCTION);
        if (latestProdAttempt.isPresent()) {
            Deployment d = latestProdAttempt.get();
            return new PublicDeploymentStatusResponse(
                    app.getId(),
                    app.getSlug(),
                    false,
                    d.getProvider(),
                    d.getEnvironment(),
                    d.getStatus(),
                    d.getDeploymentUrl(),
                    app.getProductionWebsiteUrl(),
                    d.getCommitSha(),
                    d.getDeployedAt()
            );
        }

        return new PublicDeploymentStatusResponse(
                app.getId(),
                app.getSlug(),
                false,
                null,
                DeploymentEnvironment.PRODUCTION,
                null,
                app.getLastDeploymentUrl(),
                app.getProductionWebsiteUrl(),
                app.getLastDeployedCommitSha(),
                app.getLastDeployedAt()
        );
    }

    private DeploymentResponse saveOrUpdateDeployment(
            Application app,
            DeploymentProvider provider,
            DeploymentEnvironment environment,
            DeploymentStatus status,
            String commitSha,
            String branch,
            String deploymentUrl,
            String providerDeploymentId,
            Instant deployedAt,
            String metadata
    ) {
        String validUrl = urlValidationService.validateOptionalExternalUrl(deploymentUrl, "deploymentUrl");
        String cleanExtId = (providerDeploymentId != null && !providerDeploymentId.isBlank())
                ? providerDeploymentId.trim()
                : null;

        Deployment deployment = cleanExtId != null
                ? deploymentRepository.findByProviderAndProviderDeploymentId(provider, cleanExtId).orElseGet(Deployment::new)
                : new Deployment();

        deployment.setApplication(app);
        deployment.setProvider(provider);
        deployment.setEnvironment(environment);
        deployment.setStatus(status);
        deployment.setCommitSha(commitSha);
        deployment.setBranch(branch);
        deployment.setDeploymentUrl(validUrl);
        deployment.setProviderDeploymentId(cleanExtId);
        deployment.setDeployedAt(deployedAt);
        deployment.setMetadata(metadata);

        Deployment saved = deploymentRepository.save(deployment);
        syncApplicationDeploymentSnapshotIfSuccessfulProduction(app, saved);
        return deploymentMapper.toResponse(saved);
    }

    /**
     * Only confirmed SUCCESS on PRODUCTION updates the application's live deployment fields.
     * Never marks a deployment live from a commit push or a failed/preview build.
     */
    private void syncApplicationDeploymentSnapshotIfSuccessfulProduction(Application app, Deployment deployment) {
        if (deployment.getEnvironment() == DeploymentEnvironment.PRODUCTION
                && deployment.getStatus() == DeploymentStatus.SUCCESS) {
            app.setLastSuccessfulDeploymentId(deployment.getId());
            app.setLastDeployedCommitSha(deployment.getCommitSha());
            app.setLastDeployedAt(deployment.getDeployedAt());
            if (deployment.getDeploymentUrl() != null) {
                app.setLastDeploymentUrl(deployment.getDeploymentUrl());
            }
            app.setLastDeploymentStatus(DeploymentStatus.SUCCESS.name());
            applicationRepository.save(app);
        }
    }

    private Optional<Application> resolveTargetApplication(ParsedDeploymentWebhook parsed) {
        if (parsed.applicationSlug() != null && !parsed.applicationSlug().isBlank()) {
            Optional<Application> bySlug = applicationRepository.findBySlug(parsed.applicationSlug().trim().toLowerCase(Locale.ROOT));
            if (bySlug.isPresent()) {
                return bySlug;
            }
        }
        if (parsed.gitOwner() != null && !parsed.gitOwner().isBlank()
                && parsed.gitRepoName() != null && !parsed.gitRepoName().isBlank()) {
            Optional<GitHubRepository> ghRepo = githubRepositoryRepository
                    .findByOwnerIgnoreCaseAndRepoNameIgnoreCase(parsed.gitOwner().trim(), parsed.gitRepoName().trim());
            if (ghRepo.isPresent()) {
                return Optional.of(ghRepo.get().getApplication());
            }
        }
        return Optional.empty();
    }
}
