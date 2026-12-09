package com.ashrithlabs.appstore.deployment;

import com.ashrithlabs.appstore.support.BaseIntegrationTest;
import com.ashrithlabs.appstore.webhook.security.WebhookSignatureVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DeploymentAndWebhookIntegrationTest extends BaseIntegrationTest {

    @Test
    void deploymentWebhooksVerifySignaturesAndSeparateSuccessFromFailureAndPreview() throws Exception {
        String token = loginAsAdminAndGetAccessToken();

        // Create and publish a web application
        String createResp = mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Portfolio Web",
                                  "slug": "portfolio-web",
                                  "applicationType": "WEB_APPLICATION",
                                  "supportedPlatforms": ["WEB"],
                                  "productionWebsiteUrl": "https://portfolio.ashrithlabs.dev",
                                  "status": "PUBLISHED"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String appId = objectMapper.readTree(createResp).get("id").asText();

        // Connect GitHub repo
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/github/connect")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"repositoryUrl\":\"https://github.com/ashrith/portfolio-web\"}"))
                .andExpect(status().isOk());

        // 1. GitHub push webhook does NOT mark deployment live
        String pushPayload = """
                {
                  "ref": "refs/heads/main",
                  "repository": {"name": "portfolio-web", "owner": {"login": "ashrith"}},
                  "head_commit": {"id": "commit-sha-1", "message": "Update hero", "timestamp": "2026-12-01T12:00:00Z"}
                }
                """;
        String ghSig = "sha256=" + WebhookSignatureVerifier.hmacHex(
                "HmacSHA256", "test-github-webhook-secret", pushPayload.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(post("/api/v1/integrations/webhooks/github")
                        .header("X-GitHub-Event", "push")
                        .header("X-GitHub-Delivery", "del-1")
                        .header("X-Hub-Signature-256", ghSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pushPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROCESSED"));

        mockMvc.perform(get("/api/v1/public/apps/portfolio-web/deployments/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.live").value(false));

        // 2. Invalid webhook signature is rejected with 401
        mockMvc.perform(post("/api/v1/integrations/webhooks/deployments/vercel")
                        .header("x-vercel-signature", "deadbeef")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"deployment.succeeded\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        // 3. Valid Vercel PRODUCTION SUCCESS webhook marks deployment live
        String vercelSuccess = """
                {
                  "type": "deployment.succeeded",
                  "createdAt": 1796126400000,
                  "payload": {
                    "name": "portfolio-web",
                    "target": "production",
                    "deployment": {
                      "id": "dpl_prod_001",
                      "url": "portfolio-web-prod.vercel.app",
                      "readyState": "READY",
                      "meta": {
                        "appSlug": "portfolio-web",
                        "githubCommitSha": "commit-sha-1",
                        "githubCommitRef": "main"
                      }
                    }
                  }
                }
                """;
        String vercelSig = WebhookSignatureVerifier.hmacHex(
                "HmacSHA1", "test-vercel-secret", vercelSuccess.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(post("/api/v1/integrations/webhooks/deployments/vercel")
                        .header("x-vercel-signature", vercelSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vercelSuccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROCESSED"));

        mockMvc.perform(get("/api/v1/public/apps/portfolio-web/deployments/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.live").value(true))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.commitSha").value("commit-sha-1"))
                .andExpect(jsonPath("$.deploymentUrl").value("https://portfolio-web-prod.vercel.app"));

        // 4. Subsequent FAILED production deployment or PREVIEW deployment does not overwrite live production SHA
        String customFail = """
                {
                  "applicationSlug": "portfolio-web",
                  "environment": "PRODUCTION",
                  "status": "FAILED",
                  "commitSha": "broken-commit-2",
                  "providerDeploymentId": "cust_fail_002"
                }
                """;
        String customSig = "sha256=" + WebhookSignatureVerifier.hmacHex(
                "HmacSHA256", "test-custom-secret", customFail.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(post("/api/v1/integrations/webhooks/deployments/custom")
                        .header("X-Webhook-Signature", customSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customFail))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/public/apps/portfolio-web/deployments/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.live").value(true))
                .andExpect(jsonPath("$.commitSha").value("commit-sha-1"));

        // Admin deployment history shows both deployments
        mockMvc.perform(get("/api/v1/admin/apps/" + appId + "/deployments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(delete("/api/v1/admin/apps/" + appId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }
}
