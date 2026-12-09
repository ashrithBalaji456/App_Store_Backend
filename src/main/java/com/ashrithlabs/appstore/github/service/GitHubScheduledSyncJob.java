package com.ashrithlabs.appstore.github.service;

import com.ashrithlabs.appstore.config.AppProperties;
import com.ashrithlabs.appstore.github.entity.GitHubRepository;
import com.ashrithlabs.appstore.github.repository.GitHubRepositoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GitHubScheduledSyncJob {

    private static final Logger log = LoggerFactory.getLogger(GitHubScheduledSyncJob.class);

    private final AppProperties appProperties;
    private final GitHubRepositoryRepository githubRepositoryRepository;
    private final GitHubIntegrationService gitHubIntegrationService;

    public GitHubScheduledSyncJob(
            AppProperties appProperties,
            GitHubRepositoryRepository githubRepositoryRepository,
            GitHubIntegrationService gitHubIntegrationService
    ) {
        this.appProperties = appProperties;
        this.githubRepositoryRepository = githubRepositoryRepository;
        this.gitHubIntegrationService = gitHubIntegrationService;
    }

    @Scheduled(cron = "${app.github.sync-cron:0 */30 * * * *}")
    public void syncEnabledRepositories() {
        if (!appProperties.getGithub().isSyncEnabled()) {
            return;
        }
        List<GitHubRepository> repos = githubRepositoryRepository.findAllAutoSyncableWithApplication();
        for (GitHubRepository repo : repos) {
            try {
                gitHubIntegrationService.syncRepository(repo.getApplication().getId());
            } catch (Exception ex) {
                log.warn("Scheduled GitHub sync failed for {}/{}: {}",
                        repo.getOwner(), repo.getRepoName(), ex.getMessage());
            }
        }
    }
}
