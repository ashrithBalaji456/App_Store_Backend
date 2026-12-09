package com.ashrithlabs.appstore.deployment.provider;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.ParsedDeploymentWebhook;
import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Locale;

@Component
public class CustomDeploymentWebhookParser implements DeploymentWebhookParser {

    @Override
    public DeploymentProvider supportedProvider() {
        return DeploymentProvider.CUSTOM;
    }

    @Override
    public ParsedDeploymentWebhook parse(JsonNode root, String rawPayload) {
        DeploymentEnvironment env = parseEnvironment(root.path("environment").asText("PRODUCTION"));
        DeploymentStatus status = parseStatus(root.path("status").asText("BUILDING"));
        String slug = root.path("applicationSlug").asText(root.path("slug").asText(null));
        String owner = root.path("gitOwner").asText(null);
        String repo = root.path("gitRepoName").asText(null);
        String commitSha = root.path("commitSha").asText(null);
        String branch = root.path("branch").asText(null);
        String url = root.path("deploymentUrl").asText(null);
        String extId = root.path("providerDeploymentId").asText(root.path("deploymentId").asText(null));

        Instant deployedAt = Instant.now();
        if (root.hasNonNull("deployedAt")) {
            try {
                deployedAt = Instant.parse(root.get("deployedAt").asText());
            } catch (Exception ignored) {}
        }

        return new ParsedDeploymentWebhook(
                DeploymentProvider.CUSTOM,
                slug,
                owner,
                repo,
                env,
                status,
                commitSha,
                branch,
                url,
                extId,
                deployedAt,
                rawPayload
        );
    }

    private DeploymentEnvironment parseEnvironment(String value) {
        try {
            return DeploymentEnvironment.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return DeploymentEnvironment.PRODUCTION;
        }
    }

    private DeploymentStatus parseStatus(String value) {
        try {
            return DeploymentStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return DeploymentStatus.FAILED;
        }
    }
}
