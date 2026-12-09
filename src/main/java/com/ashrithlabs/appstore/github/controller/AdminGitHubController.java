package com.ashrithlabs.appstore.github.controller;

import com.ashrithlabs.appstore.github.dto.GitHubDtos.*;
import com.ashrithlabs.appstore.github.service.GitHubIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/apps/{appId}/github")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin GitHub Integration", description = "Connect and synchronize GitHub repositories and releases")
public class AdminGitHubController {

    private final GitHubIntegrationService gitHubIntegrationService;

    public AdminGitHubController(GitHubIntegrationService gitHubIntegrationService) {
        this.gitHubIntegrationService = gitHubIntegrationService;
    }

    @GetMapping
    @Operation(summary = "Get connected GitHub repository status")
    public ResponseEntity<GitHubRepositoryResponse> getConnection(@PathVariable UUID appId) {
        return ResponseEntity.ok(gitHubIntegrationService.getConnection(appId));
    }

    @PostMapping("/connect")
    @Operation(summary = "Connect a GitHub repository to an application")
    public ResponseEntity<GitHubRepositoryResponse> connect(
            @PathVariable UUID appId,
            @Valid @RequestBody ConnectGitHubRepoRequest request
    ) {
        return ResponseEntity.ok(gitHubIntegrationService.connectRepository(appId, request));
    }

    @PostMapping("/sync")
    @Operation(summary = "Manually synchronize repository metadata, commits, and releases from GitHub")
    public ResponseEntity<GitHubSyncResultResponse> sync(@PathVariable UUID appId) {
        return ResponseEntity.ok(gitHubIntegrationService.syncRepository(appId));
    }

    @GetMapping("/commits")
    @Operation(summary = "Retrieve recent commit history from GitHub")
    public ResponseEntity<List<GitHubCommitResponse>> getCommits(
            @PathVariable UUID appId,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(gitHubIntegrationService.getCommitHistory(appId, limit));
    }

    @GetMapping("/releases")
    @Operation(summary = "Retrieve releases from GitHub")
    public ResponseEntity<List<GitHubReleaseSummaryResponse>> getReleases(
            @PathVariable UUID appId,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(gitHubIntegrationService.getGitHubReleases(appId, limit));
    }

    @DeleteMapping
    @Operation(summary = "Disconnect GitHub repository from an application")
    public ResponseEntity<Void> disconnect(@PathVariable UUID appId) {
        gitHubIntegrationService.disconnectRepository(appId);
        return ResponseEntity.noContent().build();
    }
}
