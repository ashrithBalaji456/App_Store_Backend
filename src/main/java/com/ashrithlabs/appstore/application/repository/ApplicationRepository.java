package com.ashrithlabs.appstore.application.repository;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID>, JpaSpecificationExecutor<Application> {

    Optional<Application> findBySlug(String slug);
    Optional<Application> findBySlugAndStatus(String slug, ApplicationStatus status);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);

    List<Application> findByStatusAndFeaturedTrueOrderByFeaturedOrderAscPublishedAtDesc(ApplicationStatus status);
    List<Application> findByStatusOrderByPublishedAtDesc(ApplicationStatus status);

    long countByStatus(ApplicationStatus status);

    @Query("SELECT COALESCE(SUM(a.totalDownloads), 0) FROM Application a")
    long sumTotalDownloads();

    @Query("SELECT COALESCE(SUM(a.websiteVisits), 0) FROM Application a")
    long sumWebsiteVisits();

    @Modifying
    @Query("UPDATE Application a SET a.totalDownloads = a.totalDownloads + 1 WHERE a.id = :id")
    int incrementTotalDownloads(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Application a SET a.websiteVisits = a.websiteVisits + 1 WHERE a.id = :id")
    int incrementWebsiteVisits(@Param("id") UUID id);
}
