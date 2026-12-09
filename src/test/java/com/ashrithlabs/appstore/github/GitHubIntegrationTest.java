package com.ashrithlabs.appstore.github;

import com.ashrithlabs.appstore.support.BaseIntegrationTest;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GitHubIntegrationTest extends BaseIntegrationTest {

    private static MockWebServer mockGitHub;

    @BeforeAll
    static void startServer() throws IOException {
        mockGitHub = new MockWebServer();
        mockGitHub.start();
    }

    @AfterAll
    static void stopServer() throws IOException {
        if (mockGitHub != null) {
            mockGitHub.shutdown();
        }
    }

    @DynamicPropertySource
    static void configureGitHubUrl(DynamicPropertyRegistry registry) {
        registry.add("app.github.api-base-url", () -> mockGitHub.url("/").toString().replaceAll("/$", ""));
    }

    @Test
    void syncReleasesCreatesAvailableVersionsWithoutAutoPublishingAndHandlesRateLimits() throws Exception {
        String token = loginAsAdminAndGetAccessToken();

        String createResp = mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "GitSync Tool",
                                  "slug": "gitsync-tool",
                                  "applicationType": "DESKTOP_APPLICATION",
                                  "supportedPlatforms": ["WINDOWS"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String appId = objectMapper.readTree(createResp).get("id").asText();

        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/github/connect")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://github.com/ashrith/gitsync-tool",
                                  "autoPublishReleases": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value("ashrith"))
                .andExpect(jsonPath("$.repoName").value("gitsync-tool"))
                .andExpect(jsonPath("$.autoPublishReleases").value(false));

        // Enqueue GitHub API responses: repo, commits, releases, tags
        mockGitHub.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"id":101,"name":"gitsync-tool","full_name":"ashrith/gitsync-tool","html_url":"https://github.com/ashrith/gitsync-tool","default_branch":"main","private":false}
                        """));
        mockGitHub.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        [{"sha":"abc123def456","html_url":"https://github.com/ashrith/gitsync-tool/commit/abc123","commit":{"message":"Release v2.0.0","author":{"name":"Ashrith","date":"2026-12-01T10:00:00Z"}}}]
                        """));
        mockGitHub.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        [{
                          "id": 9001,
                          "tag_name": "v2.0.0",
                          "name": "v2.0.0 Desktop",
                          "body": "Windows installer release",
                          "draft": false,
                          "prerelease": false,
                          "html_url": "https://github.com/ashrith/gitsync-tool/releases/tag/v2.0.0",
                          "published_at": "2026-12-01T10:05:00Z",
                          "assets": [
                            {"id": 55, "name": "gitsync-2.0.0-setup.exe", "size": 5242880, "browser_download_url": "https://github.com/ashrith/gitsync-tool/releases/download/v2.0.0/gitsync-2.0.0-setup.exe"}
                          ]
                        }]
                        """));
        mockGitHub.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("[{\"name\":\"v2.0.0\"}]"));

        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/github/sync")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.releasesDiscovered").value(1))
                .andExpect(jsonPath("$.versionsCreated").value(1))
                .andExpect(jsonPath("$.repository.syncStatus").value("SYNCED"))
                .andExpect(jsonPath("$.repository.latestReleaseTag").value("v2.0.0"));

        // Verify created version is AVAILABLE (NOT auto-published)
        mockMvc.perform(get("/api/v1/admin/apps/" + appId + "/versions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].versionNumber").value("2.0.0"))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"))
                .andExpect(jsonPath("$[0].assets[0].fileType").value("EXE"))
                .andExpect(jsonPath("$[0].assets[0].platform").value("WINDOWS"));

        // Simulate GitHub Rate Limit (403 with X-RateLimit-Remaining: 0)
        mockGitHub.enqueue(new MockResponse()
                .setResponseCode(403)
                .setHeader("X-RateLimit-Remaining", "0")
                .setHeader("X-RateLimit-Reset", "1796212000")
                .setBody("{\"message\":\"API rate limit exceeded\"}"));

        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/github/sync")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("GITHUB_RATE_LIMIT"));

        mockMvc.perform(get("/api/v1/admin/apps/" + appId + "/github")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncStatus").value("FAILED"));

        mockMvc.perform(delete("/api/v1/admin/apps/" + appId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }
}
