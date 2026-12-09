package com.ashrithlabs.appstore.github.repository;

import com.ashrithlabs.appstore.github.entity.GitHubRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GitHubRepositoryRepository extends JpaRepository<GitHubRepository, UUID> {
    Optional<GitHubRepository> findByApplicationId(UUID applicationId);
    Optional<GitHubRepository> findByOwnerIgnoreCaseAndRepoNameIgnoreCase(String owner, String repoName);

    @Query("SELECT g FROM GitHubRepository g JOIN FETCH g.application WHERE g.autoSyncEnabled = true AND g.syncStatus <> 'DISCONNECTED'")
    List<GitHubRepository> findAllAutoSyncableWithApplication();
}
