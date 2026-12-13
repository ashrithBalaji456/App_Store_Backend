package com.ashrithlabs.appstore.application.repository;

import com.ashrithlabs.appstore.application.entity.WebsiteVisitEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WebsiteVisitEventRepository extends JpaRepository<WebsiteVisitEvent, UUID> {
    long countByApplicationId(UUID applicationId);
}
