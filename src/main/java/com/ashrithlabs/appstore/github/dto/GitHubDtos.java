package com.ashrithlabs.appstore.github.dto;

import com.ashrithlabs.appstore.github.entity.GitHubSyncStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class GitHubDtos {

    private GitHubDtos() {}

    @Schema(description = "Connect or update a GitHub repository for an application")
    public record ConnectGitHubRepoRequest(
            @NotBlank(message = "Repository URL is required")
            @Size(max = 1024)
            String repositoryUrl,

            @Size(max = 150)
            String owner,

            @Size(max = 150)
            String repoName,

            @Size(max = 120)
            String defaultBranch,

            Boolean autoSyncEnabled,

            Boolean autoPublishReleases,

            Boolean webhookConfigured
    ) {}

    @Schema(description = "Connected GitHub repository metadata and sync status")
    public record GitHubRepositoryResponse(
            UUID id,
            UUID applicationId,
            String repositoryUrl,
            String owner,
            String repoName,
            String defaultBranch,
            GitHubSyncStatus syncStatus,
            boolean autoSyncEnabled,
            boolean autoPublishReleases,
            Instant lastSyncedAt,
            String lastSyncError,
            String latestCommitSha,
            String latestCommitMessage,
            Instant latestCommitAt,
            String latestReleaseTag,
            boolean webhookConfigured,
            Instant createdAt,
            Instant updatedAt
    ) {}

    @Schema(description = "Result of synchronizing a GitHub repository")
    public record GitHubSyncResultResponse(
            GitHubRepositoryResponse repository,
            int releasesDiscovered,
            int versionsCreated,
            int versionsUpdated,
            List<String> tagsDiscovered
    ) {}

    @Schema(description = "GitHub commit summary")
    public record GitHubCommitResponse(
            String sha,
            String message,
            String authorName,
            Instant committedAt,
            String htmlUrl
    ) {}

    @Schema(description = "GitHub release summary")
    public record GitHubReleaseSummaryResponse(
            long id,
            String tagName,
            String name,
            boolean draft,
            boolean prerelease,
            Instant publishedAt,
            String htmlUrl,
            int assetCount
    ) {}
}
