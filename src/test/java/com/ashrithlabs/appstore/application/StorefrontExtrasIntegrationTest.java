package com.ashrithlabs.appstore.application;

import com.ashrithlabs.appstore.support.BaseIntegrationTest;
import com.ashrithlabs.appstore.webhook.security.WebhookSignatureVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StorefrontExtrasIntegrationTest extends BaseIntegrationTest {

    @Test
    void categoriesScreenshotsCloneRollbackReleaseWebhookAndOpenApiWork() throws Exception {
        String token = loginAsAdminAndGetAccessToken();

        // Health endpoints & OpenAPI docs accessible without authentication
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("app-store-backend"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(head("/health"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/v1/public/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty());

        mockMvc.perform(get("/api/v1/public/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<urlset")));

        // Create custom category
        String catResp = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "AI Utilities",
                                  "slug": "ai-utilities",
                                  "description": "Local AI tools",
                                  "displayOrder": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String catId = objectMapper.readTree(catResp).get("id").asText();

        // Create & publish app in that category with GitHub repo
        String appResp = mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Local Whisper",
                                  "slug": "local-whisper",
                                  "categoryId": "%s",
                                  "applicationType": "FULL_STACK_APPLICATION",
                                  "supportedPlatforms": ["WINDOWS", "WEB"],
                                  "productionWebsiteUrl": "https://whisper.ashrithlabs.dev",
                                  "status": "PUBLISHED"
                                }
                                """.formatted(catId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String appId = objectMapper.readTree(appResp).get("id").asText();

        // Add screenshot and verify publicly
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/screenshots")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imageUrl": "https://cdn.example.com/screen1.png",
                                  "caption": "Main dashboard",
                                  "platform": "WEB",
                                  "displayOrder": 1
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/public/apps/local-whisper/screenshots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].caption").value("Main dashboard"));

        // Connect GitHub repo (autoPublishReleases = false)
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/github/connect")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"repositoryUrl\":\"https://github.com/ashrith/local-whisper\",\"autoPublishReleases\":false}"))
                .andExpect(status().isOk());

        // Trigger GitHub release webhook -> creates AVAILABLE version v1.0.0
        String releasePayload = """
                {
                  "action": "published",
                  "repository": {"name": "local-whisper", "owner": {"login": "ashrith"}},
                  "release": {
                    "id": 777,
                    "tag_name": "v1.0.0",
                    "name": "Whisper 1.0.0",
                    "body": "Initial release notes",
                    "draft": false,
                    "html_url": "https://github.com/ashrith/local-whisper/releases/tag/v1.0.0",
                    "published_at": "2026-12-01T14:00:00Z",
                    "assets": [
                      {"id": 1, "name": "whisper-win.zip", "size": 2048, "browser_download_url": "https://github.com/ashrith/local-whisper/releases/download/v1.0.0/whisper-win.zip"}
                    ]
                  }
                }
                """;
        String sig = "sha256=" + WebhookSignatureVerifier.hmacHex(
                "HmacSHA256", "test-github-webhook-secret", releasePayload.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(post("/api/v1/integrations/webhooks/github")
                        .header("X-GitHub-Event", "release")
                        .header("X-GitHub-Delivery", "rel-1")
                        .header("X-Hub-Signature-256", sig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(releasePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROCESSED"));

        // Public versions should still be empty until admin publishes v1.0.0
        mockMvc.perform(get("/api/v1/public/apps/local-whisper/versions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Admin publishes v1.0.0
        String versionsJson = mockMvc.perform(get("/api/v1/admin/apps/" + appId + "/versions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String v1Id = objectMapper.readTree(versionsJson).get(0).get("id").asText();

        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions/" + v1Id + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // Clone-based rollback to new version 1.0.1
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions/rollback")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetVersionId": "%s",
                                  "newVersionNumber": "1.0.1",
                                  "releaseName": "Hotfix rollback",
                                  "publishImmediately": true
                                }
                                """.formatted(v1Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNumber").value("1.0.1"))
                .andExpect(jsonPath("$.sourceVersionId").value(v1Id))
                .andExpect(jsonPath("$.assets", hasSize(1)));

        // Filter public apps by category
        mockMvc.perform(get("/api/v1/public/apps").param("category", "ai-utilities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].slug", hasItem("local-whisper")));

        // Record website visit clicks and verify counts across public, website info, and admin dashboard
        mockMvc.perform(post("/api/v1/public/apps/local-whisper/website/visit")
                        .header("X-Anonymous-Session", "visitor-session-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("local-whisper"))
                .andExpect(jsonPath("$.websiteVisits").value(1));

        mockMvc.perform(post("/api/v1/public/apps/local-whisper/website/visit")
                        .header("X-Anonymous-Session", "visitor-session-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.websiteVisits").value(2));

        mockMvc.perform(get("/api/v1/public/apps/local-whisper"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.websiteVisits").value(2));

        mockMvc.perform(get("/api/v1/public/apps/local-whisper/website"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.websiteVisits").value(2));

        mockMvc.perform(get("/api/v1/admin/dashboard/stats")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWebsiteVisits").value(greaterThanOrEqualTo(2)));

        // Cleanup
        mockMvc.perform(delete("/api/v1/admin/apps/" + appId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/admin/categories/" + catId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }
}
