package com.ashrithlabs.appstore.deployment.provider;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.ParsedDeploymentWebhook;
import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class NetlifyDeploymentWebhookParser implements DeploymentWebhookParser {

    @Override
    public DeploymentProvider supportedProvider() {
        return DeploymentProvider.NETLIFY;
    }

    @Override
    public ParsedDeploymentWebhook parse(JsonNode root, String rawPayload) {
        String state = root.path("state").asText("");
        String context = root.path("context").asText("production");

        DeploymentEnvironment env = "production".equalsIgnoreCase(context)
                ? DeploymentEnvironment.PRODUCTION
                : DeploymentEnvironment.PREVIEW;

        DeploymentStatus status = switch (state.toLowerCase()) {
            case "ready" -> DeploymentStatus.SUCCESS;
            case "error" -> DeploymentStatus.FAILED;
            case "building" -> DeploymentStatus.BUILDING;
            default -> DeploymentStatus.QUEUED;
        };

        String slug = root.path("name").asText(null);
        String sha = root.path("commit_ref").asText(null);
        String branch = root.path("branch").asText(null);
        String url = root.path("ssl_url").asText(root.path("deploy_ssl_url").asText(root.path("url").asText(null)));
        String extId = root.path("id").asText(null);

        Instant deployedAt = Instant.now();
        String ts = root.path("published_at").asText(root.path("updated_at").asText(null));
        if (ts != null) {
            try {
                deployedAt = Instant.parse(ts);
            } catch (Exception ignored) {}
        }

        return new ParsedDeploymentWebhook(
                DeploymentProvider.NETLIFY,
                slug,
                null,
                null,
                env,
                status,
                sha,
                branch,
                url,
                extId,
                deployedAt,
                rawPayload
        );
    }
}
