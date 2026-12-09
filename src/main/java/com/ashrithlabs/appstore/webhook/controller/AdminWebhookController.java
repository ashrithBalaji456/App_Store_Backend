package com.ashrithlabs.appstore.webhook.controller;

import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.webhook.service.WebhookService;
import com.ashrithlabs.appstore.webhook.service.WebhookService.WebhookEventSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/webhooks")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Webhooks", description = "Inspect incoming webhook delivery logs")
public class AdminWebhookController {

    private final WebhookService webhookService;

    public AdminWebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @GetMapping("/events")
    @Operation(summary = "List recorded webhook events")
    public ResponseEntity<PageResponse<WebhookEventSummary>> listEvents(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return ResponseEntity.ok(webhookService.listEvents(page, size));
    }
}
