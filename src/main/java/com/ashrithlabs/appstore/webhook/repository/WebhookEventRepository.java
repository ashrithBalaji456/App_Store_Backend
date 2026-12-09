package com.ashrithlabs.appstore.webhook.repository;

import com.ashrithlabs.appstore.webhook.entity.WebhookEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {
    Page<WebhookEvent> findAllByOrderByReceivedAtDesc(Pageable pageable);
}
