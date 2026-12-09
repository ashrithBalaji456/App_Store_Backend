package com.ashrithlabs.appstore.deployment.repository;

import com.ashrithlabs.appstore.deployment.entity.Deployment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentEnvironment;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeploymentRepository extends JpaRepository<Deployment, UUID> {
    Page<Deployment> findByApplicationIdOrderByDeployedAtDesc(UUID applicationId, Pageable pageable);
    List<Deployment> findByApplicationIdAndEnvironmentOrderByDeployedAtDesc(UUID applicationId, DeploymentEnvironment environment);
    Optional<Deployment> findFirstByApplicationIdAndEnvironmentOrderByDeployedAtDesc(UUID applicationId, DeploymentEnvironment environment);
    Optional<Deployment> findFirstByApplicationIdAndEnvironmentAndStatusOrderByDeployedAtDesc(
            UUID applicationId, DeploymentEnvironment environment, DeploymentStatus status);
    Optional<Deployment> findByProviderAndProviderDeploymentId(DeploymentProvider provider, String providerDeploymentId);
    Page<Deployment> findAllByOrderByDeployedAtDesc(Pageable pageable);
}
