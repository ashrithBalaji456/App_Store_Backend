package com.ashrithlabs.appstore.webhook.service;

import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.common.exception.UnauthorizedException;
import com.ashrithlabs.appstore.common.validation.PaginationUtils;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.service.DeploymentService;
import com.ashrithlabs.appstore.github.service.GitHubIntegrationService;
import com.ashrithlabs.appstore.webhook.entity.WebhookEvent;
import com.ashrithlabs.appstore.webhook.entity.WebhookProcessingStatus;
import com.ashrithlabs.appstore.webhook.entity.WebhookSource;
import com.ashrithlabs.appstore.webhook.repository.WebhookEventRepository;
import com.ashrithlabs.appstore.webhook.security.WebhookSignatureVerifier;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final WebhookEventRepository webhookEventRepository;
    private final ApplicationRepository applicationRepository;
    private final WebhookSignatureVerifier signatureVerifier;
    private final GitHubIntegrationService gitHubIntegrationService;
    private final DeploymentService deploymentService;
    private final ObjectMapper objectMapper;
    private final PaginationUtils paginationUtils;

    public WebhookService(
            WebhookEventRepository webhookEventRepository,
            ApplicationRepository applicationRepository,
            WebhookSignatureVerifier signatureVerifier,
            GitHubIntegrationService gitHubIntegrationService,
            DeploymentService deploymentService,
            ObjectMapper objectMapper,
            PaginationUtils paginationUtils
    ) {
        this.webhookEventRepository = webhookEventRepository;
        this.applicationRepository = applicationRepository;
        this.signatureVerifier = signatureVerifier;
        this.gitHubIntegrationService = gitHubIntegrationService;
        this.deploymentService = deploymentService;
        this.objectMapper = objectMapper;
        this.paginationUtils = paginationUtils;
    }

    public WebhookReceiptResponse handleGitHubWebhook(
            byte[] rawBody,
            String eventType,
            String deliveryId,
            String signature256
    ) {
        String payloadStr = new String(rawBody, StandardCharsets.UTF_8);
        boolean valid = signatureVerifier.verifyGitHubSignature(rawBody, signature256);

        WebhookEvent event = new WebhookEvent();
        event.setSource(WebhookSource.GITHUB);
        event.setEventType(eventType != null && !eventType.isBlank() ? eventType : "unknown");
        event.setDeliveryId(deliveryId);
        event.setSignatureValid(valid);
        event.setPayload(payloadStr);

        if (!valid) {
            event.setProcessingStatus(WebhookProcessingStatus.FAILED);
            event.setErrorMessage("Invalid or missing GitHub webhook signature");
            event.setProcessedAt(Instant.now());
            webhookEventRepository.save(event);
            throw new UnauthorizedException("Invalid webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(payloadStr);
            UUID appId = gitHubIntegrationService.processGitHubWebhook(event.getEventType(), root);
            if (appId != null) {
                applicationRepository.findById(appId).ifPresent(event::setApplication);
                event.setProcessingStatus(WebhookProcessingStatus.PROCESSED);
            } else {
                event.setProcessingStatus(WebhookProcessingStatus.IGNORED);
            }
        } catch (Exception ex) {
            log.warn("Failed processing GitHub webhook deliveryId={}: {}", deliveryId, ex.getMessage());
            event.setProcessingStatus(WebhookProcessingStatus.FAILED);
            event.setErrorMessage(ex.getMessage());
            event.setProcessedAt(Instant.now());
            webhookEventRepository.save(event);
            throw new BadRequestException("Invalid GitHub webhook payload: " + ex.getMessage());
        }

        event.setProcessedAt(Instant.now());
        WebhookEvent saved = webhookEventRepository.save(event);
        return new WebhookReceiptResponse(saved.getId(), saved.getProcessingStatus());
    }

    public WebhookReceiptResponse handleDeploymentWebhook(
            String providerName,
            byte[] rawBody,
            String signatureHeader,
            String deliveryId
    ) {
        DeploymentProvider provider = parseDeploymentProvider(providerName);
        WebhookSource source = mapSource(provider);
        String payloadStr = new String(rawBody, StandardCharsets.UTF_8);
        boolean valid = signatureVerifier.verifyDeploymentSignature(provider, rawBody, signatureHeader);

        WebhookEvent event = new WebhookEvent();
        event.setSource(source);
        event.setEventType("deployment");
        event.setDeliveryId(deliveryId);
        event.setSignatureValid(valid);
        event.setPayload(payloadStr);

        if (!valid) {
            event.setProcessingStatus(WebhookProcessingStatus.FAILED);
            event.setErrorMessage("Invalid or missing deployment webhook signature");
            event.setProcessedAt(Instant.now());
            webhookEventRepository.save(event);
            throw new UnauthorizedException("Invalid deployment webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(payloadStr);
            Optional<UUID> appId = deploymentService.processDeploymentWebhook(provider, root, payloadStr);
            if (appId.isPresent()) {
                applicationRepository.findById(appId.get()).ifPresent(event::setApplication);
                event.setProcessingStatus(WebhookProcessingStatus.PROCESSED);
            } else {
                event.setProcessingStatus(WebhookProcessingStatus.IGNORED);
            }
        } catch (Exception ex) {
            log.warn("Failed processing {} deployment webhook: {}", provider, ex.getMessage());
            event.setProcessingStatus(WebhookProcessingStatus.FAILED);
            event.setErrorMessage(ex.getMessage());
            event.setProcessedAt(Instant.now());
            webhookEventRepository.save(event);
            throw new BadRequestException("Invalid deployment webhook payload: " + ex.getMessage());
        }

        event.setProcessedAt(Instant.now());
        WebhookEvent saved = webhookEventRepository.save(event);
        return new WebhookReceiptResponse(saved.getId(), saved.getProcessingStatus());
    }

    @Transactional(readOnly = true)
    public PageResponse<WebhookEventSummary> listEvents(Integer page, Integer size) {
        Pageable pageable = paginationUtils.createPageable(page, size, "receivedAt", "desc", Set.of("receivedAt"), "receivedAt");
        Page<WebhookEventSummary> result = webhookEventRepository.findAllByOrderByReceivedAtDesc(pageable)
                .map(e -> new WebhookEventSummary(
                        e.getId(),
                        e.getSource(),
                        e.getEventType(),
                        e.getDeliveryId(),
                        e.isSignatureValid(),
                        e.getProcessingStatus(),
                        e.getApplication() != null ? e.getApplication().getId() : null,
                        e.getErrorMessage(),
                        e.getReceivedAt(),
                        e.getProcessedAt()
                ));
        return PageResponse.from(result);
    }

    private DeploymentProvider parseDeploymentProvider(String name) {
        try {
            DeploymentProvider provider = DeploymentProvider.valueOf(name.trim().toUpperCase());
            if (provider != DeploymentProvider.VERCEL
                    && provider != DeploymentProvider.RENDER
                    && provider != DeploymentProvider.NETLIFY
                    && provider != DeploymentProvider.CUSTOM) {
                throw new BadRequestException("Unsupported webhook deployment provider: " + name);
            }
            return provider;
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown deployment provider: " + name);
        }
    }

    private WebhookSource mapSource(DeploymentProvider provider) {
        return switch (provider) {
            case VERCEL -> WebhookSource.VERCEL;
            case RENDER -> WebhookSource.RENDER;
            case NETLIFY -> WebhookSource.NETLIFY;
            default -> WebhookSource.CUSTOM;
        };
    }

    public record WebhookReceiptResponse(UUID eventId, WebhookProcessingStatus status) {}

    public record WebhookEventSummary(
            UUID id,
            WebhookSource source,
            String eventType,
            String deliveryId,
            boolean signatureValid,
            WebhookProcessingStatus processingStatus,
            UUID applicationId,
            String errorMessage,
            Instant receivedAt,
            Instant processedAt
    ) {}
}
