package com.ashrithlabs.appstore.application.repository;

import com.ashrithlabs.appstore.application.entity.ApplicationScreenshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationScreenshotRepository extends JpaRepository<ApplicationScreenshot, UUID> {
    List<ApplicationScreenshot> findByApplicationIdOrderByDisplayOrderAscCreatedAtAsc(UUID applicationId);
    Optional<ApplicationScreenshot> findByIdAndApplicationId(UUID id, UUID applicationId);
}
