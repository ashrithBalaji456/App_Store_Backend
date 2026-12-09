package com.ashrithlabs.appstore.application;

import com.ashrithlabs.appstore.support.BaseIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApplicationLifecycleIntegrationTest extends BaseIntegrationTest {

    @Test
    void fullAppVersionAssetUpdateAndDownloadFlow() throws Exception {
        String token = loginAsAdminAndGetAccessToken();

        // 1. Public platform branding check
        mockMvc.perform(get("/api/v1/public/platform"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platformName").value("Ashrith Labs"));

        // 2. Create draft application without GitHub or website (manual entry)
        String createAppBody = """
                {
                  "name": "Focus Timer",
                  "slug": "focus-timer",
                  "shortDescription": "Minimalist Pomodoro timer for Android and Windows",
                  "applicationType": "ANDROID_APPLICATION",
                  "supportedPlatforms": ["ANDROID", "WINDOWS"],
                  "tags": ["productivity", "timer"]
                }
                """;
        String createResp = mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createAppBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String appId = objectMapper.readTree(createResp).get("id").asText();

        // Duplicate slug rejected with 409
        mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createAppBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_RESOURCE"));

        // Draft app MUST NOT appear publicly
        mockMvc.perform(get("/api/v1/public/apps/focus-timer"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/public/apps").param("q", "Focus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].slug", not(hasItem("focus-timer"))));

        // 3. Create version 1.0.0 & attach APK asset
        String v1Body = """
                {
                  "versionNumber": "1.0.0",
                  "releaseName": "Initial Release",
                  "releaseNotes": "First stable build"
                }
                """;
        String v1Resp = mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(v1Body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String v1Id = objectMapper.readTree(v1Resp).get("id").asText();

        // Duplicate version number rejected
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(v1Body))
                .andExpect(status().isConflict());

        String asset1Body = """
                {
                  "fileName": "focus-timer-1.0.0.apk",
                  "fileType": "APK",
                  "platform": "ANDROID",
                  "fileSize": 10485760,
                  "downloadUrl": "https://cdn.example.com/focus-timer-1.0.0.apk",
                  "storageProvider": "EXTERNAL_URL"
                }
                """;
        String asset1Resp = mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions/" + v1Id + "/assets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asset1Body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String asset1Id = objectMapper.readTree(asset1Resp).get("id").asText();

        // Cannot download asset of unpublished app/version
        mockMvc.perform(get("/api/v1/public/assets/" + asset1Id + "/download"))
                .andExpect(status().isNotFound());

        // Publish version 1.0.0 and publish app
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions/" + v1Id + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.currentPublished").value(true));

        // Published version cannot be silently overwritten
        mockMvc.perform(put("/api/v1/admin/apps/" + appId + "/versions/" + v1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"releaseNotes\":\"Silently altered\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));

        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.androidDownloadAvailable").value(true));

        // 4. Public browsing, search & filter
        mockMvc.perform(get("/api/v1/public/apps/focus-timer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPublishedVersion").value("1.0.0"));

        mockMvc.perform(get("/api/v1/public/apps").param("platform", "ANDROID").param("q", "Focus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].slug", hasItem("focus-timer")));

        // 5. Create & publish v1.1.0, check update detection, then rollback to v1.0.0
        String v2Resp = mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versionNumber\":\"1.1.0\",\"releaseName\":\"Dark Mode\",\"releaseNotes\":\"Added dark theme\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String v2Id = objectMapper.readTree(v2Resp).get("id").asText();

        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions/" + v2Id + "/publish")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        // Update detection with client installedVersion=1.0.0 -> updateAvailable=true
        mockMvc.perform(get("/api/v1/public/apps/focus-timer/updates").param("installedVersion", "1.0.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updateAvailable").value(true))
                .andExpect(jsonPath("$.latestVersion").value("1.1.0"));

        // Update detection without installedVersion -> installedVersionProvided=false, updateAvailable omitted/null
        mockMvc.perform(get("/api/v1/public/apps/focus-timer/updates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.installedVersionProvided").value(false))
                .andExpect(jsonPath("$.latestVersion").value("1.1.0"));

        // Rollback by republishing v1.0.0
        mockMvc.perform(post("/api/v1/admin/apps/" + appId + "/versions/rollback")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetVersionId\":\"" + v1Id + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versionNumber").value("1.0.0"))
                .andExpect(jsonPath("$.currentPublished").value(true));

        // 6. Download tracking (JSON mode + 302 redirect mode)
        mockMvc.perform(get("/api/v1/public/apps/focus-timer/versions/" + v1Id + "/assets/" + asset1Id + "/download")
                        .param("redirect", "false")
                        .header("X-Anonymous-Session", "anon-session-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadUrl").value("https://cdn.example.com/focus-timer-1.0.0.apk"));

        mockMvc.perform(get("/api/v1/public/assets/" + asset1Id + "/download"))
                .andExpect(status().isFound())
                .andExpect(header().string(HttpHeaders.LOCATION, "https://cdn.example.com/focus-timer-1.0.0.apk"));

        // Verify download statistics
        mockMvc.perform(get("/api/v1/admin/apps/" + appId + "/downloads/stats")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDownloads").value(2))
                .andExpect(jsonPath("$.downloadsByPlatform[0].platform").value("ANDROID"))
                .andExpect(jsonPath("$.downloadsByPlatform[0].count").value(2));

        // Dashboard stats
        mockMvc.perform(get("/api/v1/admin/dashboard/stats")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedApplications").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalDownloads").value(greaterThanOrEqualTo(2)));

        // Cleanup
        mockMvc.perform(delete("/api/v1/admin/apps/" + appId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void invalidInputsAndSsrfUrlsReturnValidationError() throws Exception {
        String token = loginAsAdminAndGetAccessToken();

        // SSRF icon URL rejected
        String badUrlApp = """
                {
                  "name": "Bad App",
                  "slug": "bad-app-ssrf",
                  "applicationType": "WEB_APPLICATION",
                  "iconUrl": "https://169.254.169.254/latest/meta-data"
                }
                """;
        mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badUrlApp))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        // Invalid slug format rejected via Bean Validation
        String invalidSlugApp = """
                {
                  "name": "Invalid Slug App",
                  "slug": "Invalid Slug!",
                  "applicationType": "OTHER"
                }
                """;
        mockMvc.perform(post("/api/v1/admin/apps")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidSlugApp))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("slug"));

        // Missing app returns 404
        mockMvc.perform(get("/api/v1/admin/apps/" + UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }
}
