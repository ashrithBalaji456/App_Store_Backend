package com.ashrithlabs.appstore.github.service;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.application.service.ApplicationService;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import com.ashrithlabs.appstore.asset.entity.StorageProvider;
import com.ashrithlabs.appstore.asset.repository.ApplicationAssetRepository;
import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.common.exception.ExternalIntegrationException;
import com.ashrithlabs.appstore.common.exception.ResourceNotFoundException;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.common.validation.VersionValidator;
import com.ashrithlabs.appstore.github.client.GitHubApiClient;
import com.ashrithlabs.appstore.github.dto.GitHubDtos.*;
import com.ashrithlabs.appstore.github.entity.GitHubRepository;
import com.ashrithlabs.appstore.github.entity.GitHubSyncStatus;
import com.ashrithlabs.appstore.github.repository.GitHubRepositoryRepository;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import com.ashrithlabs.appstore.version.entity.VersionStatus;
import com.ashrithlabs.appstore.version.repository.ApplicationVersionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.time.Instant;
import java.util.*;

@Service
public class GitHubIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(GitHubIntegrationService.class);

    private final GitHubRepositoryRepository githubRepositoryRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationVersionRepository versionRepository;
    private final ApplicationAssetRepository assetRepository;
    private final ApplicationService applicationService;
    private final GitHubApiClient gitHubApiClient;
    private final UrlValidationService urlValidationService;
    private final VersionValidator versionValidator;
    private final TransactionTemplate transactionTemplate;

    public GitHubIntegrationService(
            GitHubRepositoryRepository githubRepositoryRepository,
            ApplicationRepository applicationRepository,
            ApplicationVersionRepository versionRepository,
            ApplicationAssetRepository assetRepository,
            ApplicationService applicationService,
            GitHubApiClient gitHubApiClient,
            UrlValidationService urlValidationService,
            VersionValidator versionValidator,
            TransactionTemplate transactionTemplate
    ) {
        this.githubRepositoryRepository = githubRepositoryRepository;
        this.applicationRepository = applicationRepository;
        this.versionRepository = versionRepository;
        this.assetRepository = assetRepository;
        this.applicationService = applicationService;
        this.gitHubApiClient = gitHubApiClient;
        this.urlValidationService = urlValidationService;
        this.versionValidator = versionValidator;
        this.transactionTemplate = transactionTemplate;
    }

    public GitHubRepositoryResponse connectRepository(UUID applicationId, ConnectGitHubRepoRequest request) {
        String validUrl = urlValidationService.validateExternalUrl(request.repositoryUrl(), "repositoryUrl");
        String[] parsed = parseOwnerAndRepo(validUrl, request.owner(), request.repoName());
        String owner = parsed[0];
        String repoName = parsed[1];

        GitHubRepository saved = transactionTemplate.execute(status -> {
            Application app = applicationService.findById(applicationId);
            GitHubRepository repo = githubRepositoryRepository.findByApplicationId(applicationId)
                    .orElseGet(GitHubRepository::new);
            repo.setApplication(app);
            repo.setRepositoryUrl(validUrl);
            repo.setOwner(owner);
            repo.setRepoName(repoName);
            repo.setDefaultBranch(request.defaultBranch() != null && !request.defaultBranch().isBlank()
                    ? request.defaultBranch().trim()
                    : "main");
            repo.setSyncStatus(GitHubSyncStatus.CONNECTED);
            repo.setAutoSyncEnabled(request.autoSyncEnabled() == null || request.autoSyncEnabled());
            repo.setAutoPublishReleases(Boolean.TRUE.equals(request.autoPublishReleases()));
            repo.setWebhookConfigured(Boolean.TRUE.equals(request.webhookConfigured()));
            repo.setLastSyncError(null);

            app.setGithubRepositoryUrl(validUrl);
            app.setGithubOwner(owner);
            app.setGithubRepoName(repoName);
            applicationRepository.save(app);

            return githubRepositoryRepository.save(repo);
        });

        return toResponse(Objects.requireNonNull(saved));
    }

    public GitHubRepositoryResponse getConnection(UUID applicationId) {
        applicationService.findById(applicationId);
        GitHubRepository repo = githubRepositoryRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("No GitHub repository connected to this application"));
        return toResponse(repo);
    }

    public void disconnectRepository(UUID applicationId) {
        transactionTemplate.executeWithoutResult(status -> {
            Application app = applicationService.findById(applicationId);
            GitHubRepository repo = githubRepositoryRepository.findByApplicationId(applicationId)
                    .orElseThrow(() -> new ResourceNotFoundException("No GitHub repository connected to this application"));
            githubRepositoryRepository.delete(repo);
            app.setGithubRepositoryUrl(null);
            app.setGithubOwner(null);
            app.setGithubRepoName(null);
            applicationRepository.save(app);
        });
    }

    public GitHubSyncResultResponse syncRepository(UUID applicationId) {
        GitHubRepository repoSnapshot = githubRepositoryRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("No GitHub repository connected to this application"));

        String owner = repoSnapshot.getOwner();
        String repoName = repoSnapshot.getRepoName();

        try {
            // Perform external HTTP calls outside DB transaction
            GitHubApiClient.RepoInfo repoInfo = gitHubApiClient.fetchRepository(owner, repoName);
            String branch = (repoInfo != null && repoInfo.defaultBranch() != null)
                    ? repoInfo.defaultBranch()
                    : repoSnapshot.getDefaultBranch();

            List<GitHubApiClient.CommitInfo> commits = gitHubApiClient.fetchCommits(owner, repoName, branch, 1);
            List<GitHubApiClient.ReleaseInfo> releases = gitHubApiClient.fetchReleases(owner, repoName, 10);
            List<GitHubApiClient.TagInfo> tags = gitHubApiClient.fetchTags(owner, repoName, 20);

            return Objects.requireNonNull(transactionTemplate.execute(status -> {
                GitHubRepository repo = githubRepositoryRepository.findByApplicationId(applicationId)
                        .orElseThrow(() -> new ResourceNotFoundException("GitHub repository connection removed"));
                Application app = repo.getApplication();

                if (repoInfo != null && repoInfo.defaultBranch() != null) {
                    repo.setDefaultBranch(repoInfo.defaultBranch());
                }

                if (!commits.isEmpty()) {
                    GitHubApiClient.CommitInfo latestCommit = commits.get(0);
                    repo.setLatestCommitSha(latestCommit.sha());
                    if (latestCommit.commit() != null) {
                        repo.setLatestCommitMessage(truncate(latestCommit.commit().message(), 490));
                        if (latestCommit.commit().author() != null) {
                            repo.setLatestCommitAt(latestCommit.commit().author().date());
                        }
                    }
                }

                int created = 0;
                int updated = 0;
                List<GitHubApiClient.ReleaseInfo> validReleases = releases.stream()
                        .filter(r -> !r.draft() && r.tagName() != null && !r.tagName().isBlank())
                        .toList();

                for (GitHubApiClient.ReleaseInfo release : validReleases) {
                    UpsertOutcome outcome = upsertVersionFromRelease(app, repo, release);
                    if (outcome == UpsertOutcome.CREATED) created++;
                    else if (outcome == UpsertOutcome.UPDATED) updated++;
                }

                if (!validReleases.isEmpty()) {
                    GitHubApiClient.ReleaseInfo newest = validReleases.get(0);
                    repo.setLatestReleaseTag(newest.tagName());
                    app.setLatestAvailableVersion(normalizeVersionFromTag(newest.tagName()));
                    applicationRepository.save(app);
                }

                repo.setSyncStatus(GitHubSyncStatus.SYNCED);
                repo.setLastSyncedAt(Instant.now());
                repo.setLastSyncError(null);
                GitHubRepository savedRepo = githubRepositoryRepository.save(repo);

                List<String> discoveredTags = tags.stream().map(GitHubApiClient.TagInfo::name).toList();
                return new GitHubSyncResultResponse(
                        toResponse(savedRepo),
                        validReleases.size(),
                        created,
                        updated,
                        discoveredTags
                );
            }));
        } catch (ExternalIntegrationException ex) {
            recordSyncFailure(applicationId, ex.getMessage());
            throw ex;
        } catch (RuntimeException ex) {
            recordSyncFailure(applicationId, ex.getMessage());
            throw ex;
        }
    }

    public List<GitHubCommitResponse> getCommitHistory(UUID applicationId, int limit) {
        GitHubRepository repo = githubRepositoryRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("No GitHub repository connected to this application"));
        return gitHubApiClient.fetchCommits(repo.getOwner(), repo.getRepoName(), repo.getDefaultBranch(), limit)
                .stream()
                .map(c -> new GitHubCommitResponse(
                        c.sha(),
                        c.commit() != null ? c.commit().message() : null,
                        c.commit() != null && c.commit().author() != null ? c.commit().author().name() : null,
                        c.commit() != null && c.commit().author() != null ? c.commit().author().date() : null,
                        c.htmlUrl()
                ))
                .toList();
    }

    public List<GitHubReleaseSummaryResponse> getGitHubReleases(UUID applicationId, int limit) {
        GitHubRepository repo = githubRepositoryRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("No GitHub repository connected to this application"));
        return gitHubApiClient.fetchReleases(repo.getOwner(), repo.getRepoName(), limit)
                .stream()
                .map(r -> new GitHubReleaseSummaryResponse(
                        r.id() != null ? r.id() : 0L,
                        r.tagName(),
                        r.name(),
                        r.draft(),
                        r.prerelease(),
                        r.publishedAt(),
                        r.htmlUrl(),
                        r.assets() != null ? r.assets().size() : 0
                ))
                .toList();
    }

    public UUID processGitHubWebhook(String eventType, JsonNode root) {
        JsonNode repoNode = root.path("repository");
        String owner = repoNode.path("owner").path("login").asText("");
        if (owner.isBlank()) {
            owner = repoNode.path("owner").path("name").asText("");
        }
        String repoName = repoNode.path("name").asText("");
        if (owner.isBlank() || repoName.isBlank()) {
            return null;
        }

        final String finalOwner = owner;
        final String finalRepoName = repoName;

        return transactionTemplate.execute(status -> {
            Optional<GitHubRepository> optRepo = githubRepositoryRepository
                    .findByOwnerIgnoreCaseAndRepoNameIgnoreCase(finalOwner, finalRepoName);
            if (optRepo.isEmpty()) {
                return null;
            }
            GitHubRepository repo = optRepo.get();
            Application app = repo.getApplication();

            if ("release".equalsIgnoreCase(eventType)) {
                String action = root.path("action").asText("");
                JsonNode releaseNode = root.path("release");
                boolean isDraft = releaseNode.path("draft").asBoolean(false);
                if (!isDraft && ("published".equalsIgnoreCase(action)
                        || "released".equalsIgnoreCase(action)
                        || "edited".equalsIgnoreCase(action))) {
                    GitHubApiClient.ReleaseInfo releaseInfo = parseWebhookRelease(releaseNode);
                    if (releaseInfo.tagName() != null && !releaseInfo.tagName().isBlank()) {
                        upsertVersionFromRelease(app, repo, releaseInfo);
                        repo.setLatestReleaseTag(releaseInfo.tagName());
                        repo.setLastSyncedAt(Instant.now());
                        repo.setSyncStatus(GitHubSyncStatus.SYNCED);
                        repo.setWebhookConfigured(true);
                        app.setLatestAvailableVersion(normalizeVersionFromTag(releaseInfo.tagName()));
                        applicationRepository.save(app);
                        githubRepositoryRepository.save(repo);
                    }
                }
            } else if ("push".equalsIgnoreCase(eventType)) {
                String ref = root.path("ref").asText("");
                String defaultBranch = repo.getDefaultBranch() != null ? repo.getDefaultBranch() : "main";
                if (ref.equals("refs/heads/" + defaultBranch)) {
                    JsonNode headCommit = root.path("head_commit");
                    if (!headCommit.isMissingNode() && !headCommit.isNull()) {
                        repo.setLatestCommitSha(headCommit.path("id").asText(null));
                        repo.setLatestCommitMessage(truncate(headCommit.path("message").asText(null), 490));
                        String ts = headCommit.path("timestamp").asText(null);
                        if (ts != null) {
                            try {
                                repo.setLatestCommitAt(Instant.parse(ts));
                            } catch (Exception ignored) {}
                        }
                        repo.setLastSyncedAt(Instant.now());
                        repo.setWebhookConfigured(true);
                        githubRepositoryRepository.save(repo);
                    }
                }
            }

            return app.getId();
        });
    }

    private void recordSyncFailure(UUID applicationId, String errorMessage) {
        transactionTemplate.executeWithoutResult(status ->
                githubRepositoryRepository.findByApplicationId(applicationId).ifPresent(repo -> {
                    repo.setSyncStatus(GitHubSyncStatus.FAILED);
                    repo.setLastSyncError(truncate(errorMessage, 1000));
                    githubRepositoryRepository.save(repo);
                })
        );
    }

    private UpsertOutcome upsertVersionFromRelease(
            Application app,
            GitHubRepository repo,
            GitHubApiClient.ReleaseInfo release
    ) {
        String versionNumber = normalizeVersionFromTag(release.tagName());
        Optional<ApplicationVersion> existingOpt = versionRepository
                .findByApplicationIdAndVersionNumber(app.getId(), versionNumber);

        ApplicationVersion version;
        UpsertOutcome outcome;
        if (existingOpt.isPresent()) {
            version = existingOpt.get();
            // Never silently overwrite already published versions
            if (version.getStatus() == VersionStatus.PUBLISHED) {
                return UpsertOutcome.SKIPPED;
            }
            outcome = UpsertOutcome.UPDATED;
        } else {
            version = new ApplicationVersion();
            version.setApplication(app);
            version.setVersionNumber(versionNumber);
            version.setStatus(repo.isAutoPublishReleases() ? VersionStatus.PUBLISHED : VersionStatus.AVAILABLE);
            outcome = UpsertOutcome.CREATED;
        }

        version.setReleaseName(release.name() != null && !release.name().isBlank() ? release.name() : release.tagName());
        version.setReleaseNotes(release.body());
        version.setReleaseDate(release.publishedAt() != null ? release.publishedAt() : Instant.now());
        version.setGithubReleaseId(release.id());
        version.setGithubReleaseTag(release.tagName());
        version.setGithubReleaseUrl(urlValidationService.validateOptionalExternalUrl(release.htmlUrl(), "githubReleaseUrl"));

        if (repo.isAutoPublishReleases() && version.getStatus() != VersionStatus.PUBLISHED) {
            version.setStatus(VersionStatus.PUBLISHED);
        }
        if (version.getStatus() == VersionStatus.PUBLISHED && version.getPublishedAt() == null) {
            version.setPublishedAt(Instant.now());
        }

        ApplicationVersion savedVersion = versionRepository.save(version);

        // Sync assets for non-published versions (or newly created auto-published versions)
        if (release.assets() != null && !release.assets().isEmpty()) {
            List<ApplicationAsset> existingAssets = assetRepository.findByVersionIdOrderByCreatedAtAsc(savedVersion.getId());
            if (existingAssets.isEmpty() || outcome == UpsertOutcome.UPDATED) {
                if (outcome == UpsertOutcome.UPDATED && !existingAssets.isEmpty()) {
                    assetRepository.deleteAll(existingAssets);
                }
                for (GitHubApiClient.ReleaseAssetInfo assetInfo : release.assets()) {
                    if (assetInfo.browserDownloadUrl() == null || assetInfo.browserDownloadUrl().isBlank()) {
                        continue;
                    }
                    String validAssetUrl = urlValidationService.validateExternalUrl(assetInfo.browserDownloadUrl(), "assetDownloadUrl");
                    ApplicationAsset asset = new ApplicationAsset();
                    asset.setVersion(savedVersion);
                    asset.setFileName(assetInfo.name());
                    asset.setFileType(inferFileType(assetInfo.name()));
                    asset.setPlatform(inferPlatform(assetInfo.name(), asset.getFileType()));
                    asset.setFileSize(assetInfo.size());
                    asset.setDownloadUrl(validAssetUrl);
                    asset.setStorageProvider(StorageProvider.GITHUB_RELEASE);
                    assetRepository.save(asset);
                }
            }
        }

        if (savedVersion.getStatus() == VersionStatus.PUBLISHED) {
            app.setCurrentPublishedVersion(savedVersion.getVersionNumber());
            app.setCurrentPublishedVersionId(savedVersion.getId());
            if (savedVersion.getReleaseNotes() != null) {
                app.setReleaseNotes(savedVersion.getReleaseNotes());
            }
            applicationRepository.save(app);
            applicationService.refreshDownloadAvailabilityFromVersion(app, savedVersion.getId());
        }

        return outcome;
    }

    private GitHubApiClient.ReleaseInfo parseWebhookRelease(JsonNode node) {
        List<GitHubApiClient.ReleaseAssetInfo> assets = new ArrayList<>();
        JsonNode assetsNode = node.path("assets");
        if (assetsNode.isArray()) {
            for (JsonNode a : assetsNode) {
                assets.add(new GitHubApiClient.ReleaseAssetInfo(
                        a.path("id").asLong(0L),
                        a.path("name").asText("asset"),
                        a.hasNonNull("size") ? a.get("size").asLong() : null,
                        a.path("browser_download_url").asText("")
                ));
            }
        }
        Instant publishedAt = null;
        if (node.hasNonNull("published_at")) {
            try {
                publishedAt = Instant.parse(node.get("published_at").asText());
            } catch (Exception ignored) {}
        }
        return new GitHubApiClient.ReleaseInfo(
                node.hasNonNull("id") ? node.get("id").asLong() : null,
                node.path("tag_name").asText(""),
                node.path("name").asText(null),
                node.path("body").asText(null),
                node.path("draft").asBoolean(false),
                node.path("prerelease").asBoolean(false),
                node.path("html_url").asText(null),
                publishedAt,
                assets
        );
    }

    private String normalizeVersionFromTag(String tagName) {
        String trimmed = tagName.trim();
        if (trimmed.length() > 1 && (trimmed.charAt(0) == 'v' || trimmed.charAt(0) == 'V')
                && Character.isDigit(trimmed.charAt(1))) {
            return versionValidator.validateAndNormalize(trimmed.substring(1));
        }
        return versionValidator.validateAndNormalize(trimmed);
    }

    private AssetFileType inferFileType(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".apk")) return AssetFileType.APK;
        if (lower.endsWith(".aab")) return AssetFileType.AAB;
        if (lower.endsWith(".exe")) return AssetFileType.EXE;
        if (lower.endsWith(".msi")) return AssetFileType.MSI;
        if (lower.endsWith(".zip")) return AssetFileType.ZIP;
        if (lower.endsWith(".dmg")) return AssetFileType.DMG;
        if (lower.endsWith(".deb")) return AssetFileType.DEB;
        if (lower.endsWith(".appimage")) return AssetFileType.APPIMAGE;
        return AssetFileType.OTHER;
    }

    private Platform inferPlatform(String fileName, AssetFileType type) {
        return switch (type) {
            case APK, AAB -> Platform.ANDROID;
            case EXE, MSI -> Platform.WINDOWS;
            case DMG -> Platform.MACOS;
            case DEB, APPIMAGE -> Platform.LINUX;
            default -> {
                String lower = fileName.toLowerCase(Locale.ROOT);
                if (lower.contains("android")) yield Platform.ANDROID;
                if (lower.contains("win") || lower.contains("windows")) yield Platform.WINDOWS;
                if (lower.contains("mac") || lower.contains("darwin") || lower.contains("osx")) yield Platform.MACOS;
                if (lower.contains("linux")) yield Platform.LINUX;
                yield Platform.CROSS_PLATFORM;
            }
        };
    }

    private String[] parseOwnerAndRepo(String repoUrl, String explicitOwner, String explicitRepo) {
        if (explicitOwner != null && !explicitOwner.isBlank() && explicitRepo != null && !explicitRepo.isBlank()) {
            return new String[]{explicitOwner.trim(), explicitRepo.trim()};
        }
        URI uri = URI.create(repoUrl);
        String path = uri.getPath();
        if (path != null) {
            String[] segments = path.replaceAll("^/+|/+$", "").split("/");
            if (segments.length >= 2) {
                String owner = segments[0];
                String repo = segments[1].endsWith(".git")
                        ? segments[1].substring(0, segments[1].length() - 4)
                        : segments[1];
                return new String[]{owner, repo};
            }
        }
        throw new BadRequestException("Could not determine GitHub repository owner and name from URL");
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() > maxLen ? val.substring(0, maxLen) : val;
    }

    private GitHubRepositoryResponse toResponse(GitHubRepository repo) {
        return new GitHubRepositoryResponse(
                repo.getId(),
                repo.getApplication().getId(),
                repo.getRepositoryUrl(),
                repo.getOwner(),
                repo.getRepoName(),
                repo.getDefaultBranch(),
                repo.getSyncStatus(),
                repo.isAutoSyncEnabled(),
                repo.isAutoPublishReleases(),
                repo.getLastSyncedAt(),
                repo.getLastSyncError(),
                repo.getLatestCommitSha(),
                repo.getLatestCommitMessage(),
                repo.getLatestCommitAt(),
                repo.getLatestReleaseTag(),
                repo.isWebhookConfigured(),
                repo.getCreatedAt(),
                repo.getUpdatedAt()
        );
    }

    private enum UpsertOutcome {
        CREATED, UPDATED, SKIPPED
    }
}
