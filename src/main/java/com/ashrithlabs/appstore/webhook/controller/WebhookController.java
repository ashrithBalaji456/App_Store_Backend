package com.ashrithlabs.appstore.webhook.controller;

import com.ashrithlabs.appstore.webhook.service.WebhookService;
import com.ashrithlabs.appstore.webhook.service.WebhookService.WebhookReceiptResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/integrations/webhooks")
@Tag(name = "Integrations & Webhooks", description = "Verified webhook receivers for GitHub and deployment platforms")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/github")
    @Operation(summary = "Receive GitHub repository/release webhook events")
    public ResponseEntity<WebhookReceiptResponse> receiveGitHubWebhook(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-GitHub-Event", required = false) String eventType,
            @RequestHeader(value = "X-GitHub-Delivery", required = false) String deliveryId,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature256
    ) {
        return ResponseEntity.ok(webhookService.handleGitHubWebhook(rawBody, eventType, deliveryId, signature256));
    }

    @PostMapping("/deployments/{provider}")
    @Operation(summary = "Receive deployment provider webhook notifications (vercel, render, netlify, custom)")
    public ResponseEntity<WebhookReceiptResponse> receiveDeploymentWebhook(
            @PathVariable String provider,
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "x-vercel-signature", required = false) String vercelSig,
            @RequestHeader(value = "Render-Signature", required = false) String renderSig,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String genericSig,
            @RequestHeader(value = "X-Webhook-Delivery", required = false) String deliveryId
    ) {
        String effectiveSig = firstNonBlank(vercelSig, renderSig, genericSig);
        return ResponseEntity.ok(webhookService.handleDeploymentWebhook(provider, rawBody, effectiveSig, deliveryId));
    }

    private String firstNonBlank(String... candidates) {
        for (String c : candidates) {
            if (c != null && !c.isBlank()) {
                return c;
            }
        }
        return null;
    }
}
