package com.ashrithlabs.appstore.deployment.mapper;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.DeploymentResponse;
import com.ashrithlabs.appstore.deployment.entity.Deployment;
import org.springframework.stereotype.Component;

@Component
public class DeploymentMapper {

    public DeploymentResponse toResponse(Deployment deployment) {
        return new DeploymentResponse(
                deployment.getId(),
                deployment.getApplication().getId(),
                deployment.getApplication().getSlug(),
                deployment.getProvider(),
                deployment.getEnvironment(),
                deployment.getCommitSha(),
                deployment.getBranch(),
                deployment.getDeploymentUrl(),
                deployment.getStatus(),
                deployment.getDeployedAt(),
                deployment.getProviderDeploymentId(),
                deployment.getMetadata(),
                deployment.getCreatedAt(),
                deployment.getUpdatedAt()
        );
    }
}
