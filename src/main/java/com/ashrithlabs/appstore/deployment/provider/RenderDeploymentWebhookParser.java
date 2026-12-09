package com.ashrithlabs.appstore.deployment.provider;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.ParsedDeploymentWebhook;
import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class RenderDeploymentWebhookParser implements DeploymentWebhookParser {

    @Override
    public DeploymentProvider supportedProvider() {
        return DeploymentProvider.RENDER;
    }

    @Override
    public ParsedDeploymentWebhook parse(JsonNode root, String rawPayload) {
        String type = root.path("type").asText("");
        JsonNode data = root.path("data");
        JsonNode deploy = data.has("deploy") ? data.path("deploy") : data;
        JsonNode service = data.path("service");

        String statusStr = data.path("status").asText(deploy.path("status").asText(""));
        DeploymentStatus status = mapStatus(type, statusStr);

        String envStr = service.path("environment").asText(data.path("environment").asText("production"));
        DeploymentEnvironment env = "preview".equalsIgnoreCase(envStr)
                ? DeploymentEnvironment.PREVIEW
                : "staging".equalsIgnoreCase(envStr) ? DeploymentEnvironment.STAGING : DeploymentEnvironment.PRODUCTION;

        String slug = data.path("applicationSlug").asText(service.path("slug").asText(service.path("name").asText(null)));
        String commitSha = deploy.path("commit").path("id").asText(data.path("commitId").asText(null));
        String branch = service.path("branch").asText(null);
        String url = service.path("serviceDetails").path("url").asText(data.path("url").asText(null));
        String extId = deploy.path("id").asText(data.path("id").asText(null));

        Instant deployedAt = Instant.now();
        String ts = root.path("timestamp").asText(null);
        if (ts != null) {
            try {
                deployedAt = Instant.parse(ts);
            } catch (Exception ignored) {}
        }

        return new ParsedDeploymentWebhook(
                DeploymentProvider.RENDER,
                slug,
                null,
                null,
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

    private DeploymentStatus mapStatus(String type, String status) {
        String s = (type + " " + status).toLowerCase();
        if (s.contains("live") || s.contains("succeeded") || s.contains("success")) {
            return DeploymentStatus.SUCCESS;
        }
        if (s.contains("failed") || s.contains("build_failed") || s.contains("update_failed")) {
            return DeploymentStatus.FAILED;
        }
        if (s.contains("canceled") || s.contains("cancelled")) {
            return DeploymentStatus.CANCELED;
        }
        if (s.contains("building") || s.contains("in_progress") || s.contains("started")) {
            return DeploymentStatus.BUILDING;
        }
        return DeploymentStatus.QUEUED;
    }
}
