package com.ashrithlabs.appstore.github.client;

import com.ashrithlabs.appstore.common.exception.ExternalIntegrationException;
import com.ashrithlabs.appstore.config.AppProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

@Component
public class GitHubApiClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubApiClient.class);

    private final RestClient restClient;
    private final AppProperties appProperties;

    public GitHubApiClient(AppProperties appProperties) {
        this.appProperties = appProperties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(appProperties.getGithub().getConnectTimeoutMs());
        factory.setReadTimeout(appProperties.getGithub().getReadTimeoutMs());

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(appProperties.getGithub().getApiBaseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .defaultHeader(HttpHeaders.USER_AGENT, "AshrithLabs-AppStore/1.0");

        this.restClient = builder.build();
    }

    public RepoInfo fetchRepository(String owner, String repo) {
        return executeWithRetry("fetch repository " + owner + "/" + repo, () ->
                authorizedGet("/repos/{owner}/{repo}", owner, repo)
                        .retrieve()
                        .body(RepoInfo.class)
        );
    }

    public List<CommitInfo> fetchCommits(String owner, String repo, String branch, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return executeWithRetry("fetch commits " + owner + "/" + repo, () -> {
            String uri = branch != null && !branch.isBlank()
                    ? "/repos/{owner}/{repo}/commits?sha={branch}&per_page={limit}"
                    : "/repos/{owner}/{repo}/commits?per_page={limit}";
            RestClient.RequestHeadersSpec<?> spec = branch != null && !branch.isBlank()
                    ? authorizedGet(uri, owner, repo, branch, safeLimit)
                    : authorizedGet(uri, owner, repo, safeLimit);
            List<CommitInfo> commits = spec.retrieve().body(new ParameterizedTypeReference<>() {});
            return commits != null ? commits : List.of();
        });
    }

    public List<ReleaseInfo> fetchReleases(String owner, String repo, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 30));
        return executeWithRetry("fetch releases " + owner + "/" + repo, () -> {
            List<ReleaseInfo> releases = authorizedGet("/repos/{owner}/{repo}/releases?per_page={limit}", owner, repo, safeLimit)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return releases != null ? releases : List.of();
        });
    }

    public List<TagInfo> fetchTags(String owner, String repo, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return executeWithRetry("fetch tags " + owner + "/" + repo, () -> {
            List<TagInfo> tags = authorizedGet("/repos/{owner}/{repo}/tags?per_page={limit}", owner, repo, safeLimit)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return tags != null ? tags : List.of();
        });
    }

    private RestClient.RequestHeadersSpec<?> authorizedGet(String uriTemplate, Object... uriVars) {
        RestClient.RequestHeadersUriSpec<?> spec = restClient.get();
        RestClient.RequestHeadersSpec<?> headersSpec = spec.uri(uriTemplate, uriVars);
        String token = appProperties.getGithub().getToken();
        if (token != null && !token.isBlank()) {
            headersSpec = headersSpec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token.trim());
        }
        return headersSpec;
    }

    private <T> T executeWithRetry(String operation, Supplier<T> action) {
        int maxRetries = Math.max(0, appProperties.getGithub().getMaxRetries());
        int attempt = 0;
        while (true) {
            try {
                return action.get();
            } catch (RestClientResponseException ex) {
                HttpStatusCode status = ex.getStatusCode();
                if (isRateLimited(status, ex.getResponseHeaders())) {
                    String reset = ex.getResponseHeaders() != null
                            ? ex.getResponseHeaders().getFirst("X-RateLimit-Reset")
                            : null;
                    throw new ExternalIntegrationException(
                            HttpStatus.TOO_MANY_REQUESTS,
                            "GITHUB_RATE_LIMIT",
                            "GitHub API rate limit exceeded while trying to " + operation
                                    + (reset != null ? " (reset epoch: " + reset + ")" : ""),
                            ex
                    );
                }
                if (status.value() == 404) {
                    throw new ExternalIntegrationException(
                            HttpStatus.NOT_FOUND,
                            "GITHUB_RESOURCE_NOT_FOUND",
                            "GitHub resource not found during " + operation,
                            ex
                    );
                }
                if (status.value() == 401 || status.value() == 403) {
                    throw new ExternalIntegrationException(
                            HttpStatus.BAD_GATEWAY,
                            "GITHUB_AUTH_ERROR",
                            "GitHub rejected authentication/authorization during " + operation,
                            ex
                    );
                }
                if (status.is5xxServerError() && attempt < maxRetries) {
                    attempt++;
                    log.warn("Transient GitHub 5xx ({}) during {}, retrying attempt {}/{}",
                            status.value(), operation, attempt, maxRetries);
                    sleepBackoff(attempt);
                    continue;
                }
                throw new ExternalIntegrationException(
                        HttpStatus.BAD_GATEWAY,
                        "GITHUB_API_ERROR",
                        "GitHub API returned HTTP " + status.value() + " during " + operation,
                        ex
                );
            } catch (ResourceAccessException ex) {
                if (attempt < maxRetries) {
                    attempt++;
                    log.warn("Network error during GitHub {}, retrying attempt {}/{}", operation, attempt, maxRetries);
                    sleepBackoff(attempt);
                    continue;
                }
                throw new ExternalIntegrationException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "GITHUB_UNREACHABLE",
                        "Failed to reach GitHub API during " + operation,
                        ex
                );
            }
        }
    }

    private boolean isRateLimited(HttpStatusCode status, HttpHeaders headers) {
        if (status.value() == 429) {
            return true;
        }
        if (status.value() == 403 && headers != null) {
            String remaining = headers.getFirst("X-RateLimit-Remaining");
            return "0".equals(remaining);
        }
        return false;
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(200L * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RepoInfo(
            Long id,
            String name,
            @JsonProperty("full_name") String fullName,
            @JsonProperty("html_url") String htmlUrl,
            @JsonProperty("default_branch") String defaultBranch,
            @JsonProperty("private") boolean isPrivate
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CommitInfo(
            String sha,
            @JsonProperty("html_url") String htmlUrl,
            CommitDetail commit
    ) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record CommitDetail(
                String message,
                CommitAuthor author
        ) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record CommitAuthor(
                String name,
                Instant date
        ) {}
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseInfo(
            Long id,
            @JsonProperty("tag_name") String tagName,
            String name,
            String body,
            boolean draft,
            boolean prerelease,
            @JsonProperty("html_url") String htmlUrl,
            @JsonProperty("published_at") Instant publishedAt,
            List<ReleaseAssetInfo> assets
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseAssetInfo(
            Long id,
            String name,
            Long size,
            @JsonProperty("browser_download_url") String browserDownloadUrl
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TagInfo(
            String name
    ) {}
}
