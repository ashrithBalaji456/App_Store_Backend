package com.ashrithlabs.appstore.deployment.provider;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.ParsedDeploymentWebhook;
import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class VercelDeploymentWebhookParser implements DeploymentWebhookParser {

    @Override
    public DeploymentProvider supportedProvider() {
        return DeploymentProvider.VERCEL;
    }

    @Override
    public ParsedDeploymentWebhook parse(JsonNode root, String rawPayload) {
        String type = root.path("type").asText("");
        JsonNode payloadNode = root.path("payload");
        JsonNode deploymentNode = payloadNode.has("deployment") ? payloadNode.path("deployment") : payloadNode;
        JsonNode meta = deploymentNode.path("meta");

        String target = payloadNode.path("target").asText(deploymentNode.path("target").asText(""));
        DeploymentEnvironment env = "production".equalsIgnoreCase(target)
                ? DeploymentEnvironment.PRODUCTION
                : DeploymentEnvironment.PREVIEW;

        DeploymentStatus status = mapStatus(type, deploymentNode.path("readyState").asText(""));
        String url = deploymentNode.path("url").asText(null);
        if (url != null && !url.isBlank() && !url.startsWith("http")) {
            url = "https://" + url;
        }

        String slug = meta.path("appSlug").asText(payloadNode.path("name").asText(null));
        String owner = meta.path("githubCommitOrg").asText(meta.path("githubOrg").asText(null));
        String repo = meta.path("githubCommitRepo").asText(meta.path("githubRepo").asText(null));
        String sha = meta.path("githubCommitSha").asText(null);
        String branch = meta.path("githubCommitRef").asText(null);
        String extId = deploymentNode.path("id").asText(null);

        Instant deployedAt = Instant.now();
        if (root.hasNonNull("createdAt")) {
            deployedAt = Instant.ofEpochMilli(root.get("createdAt").asLong());
        }

        return new ParsedDeploymentWebhook(
                DeploymentProvider.VERCEL,
                slug,
                owner,
                repo,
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

    private DeploymentStatus mapStatus(String eventType, String readyState) {
        String combined = (eventType + " " + readyState).toLowerCase();
        if (combined.contains("succeeded") || combined.contains("ready")) {
            return DeploymentStatus.SUCCESS;
        }
        if (combined.contains("error") || combined.contains("failed")) {
            return DeploymentStatus.FAILED;
        }
        if (combined.contains("canceled") || combined.contains("cancelled")) {
            return DeploymentStatus.CANCELED;
        }
        if (combined.contains("created") || combined.contains("building")) {
            return DeploymentStatus.BUILDING;
        }
        return DeploymentStatus.QUEUED;
    }
}
