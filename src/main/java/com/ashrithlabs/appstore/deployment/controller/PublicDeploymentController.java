package com.ashrithlabs.appstore.deployment.controller;

import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.PublicDeploymentStatusResponse;
import com.ashrithlabs.appstore.deployment.service.DeploymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/apps/{slug}/deployments")
@Tag(name = "Public Storefront", description = "Public deployment status")
public class PublicDeploymentController {

    private final DeploymentService deploymentService;

    public PublicDeploymentController(DeploymentService deploymentService) {
        this.deploymentService = deploymentService;
    }

    @GetMapping("/latest")
    @Operation(summary = "Get latest production deployment status for a published application")
    public ResponseEntity<PublicDeploymentStatusResponse> getLatestStatus(@PathVariable String slug) {
        return ResponseEntity.ok(deploymentService.getPublicDeploymentStatus(slug));
    }
}
