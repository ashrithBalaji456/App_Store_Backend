package com.ashrithlabs.appstore.deployment.provider;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.ParsedDeploymentWebhook;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.fasterxml.jackson.databind.JsonNode;

public interface DeploymentWebhookParser {
    DeploymentProvider supportedProvider();
    ParsedDeploymentWebhook parse(JsonNode root, String rawPayload);
}
