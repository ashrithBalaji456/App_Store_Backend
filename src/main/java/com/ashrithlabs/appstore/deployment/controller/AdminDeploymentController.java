package com.ashrithlabs.appstore.deployment.controller;

import com.ashrithlabs.appstore.common.dto.PageResponse;
import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.DeploymentResponse;
import com.ashrithlabs.appstore.deployment.dto.DeploymentDtos.ManualDeploymentRequest;
import com.ashrithlabs.appstore.deployment.entity.DeploymentStatus;
import com.ashrithlabs.appstore.deployment.service.DeploymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Deployments", description = "Deployment history and manual deployment status updates")
public class AdminDeploymentController {

    private final DeploymentService deploymentService;

    public AdminDeploymentController(DeploymentService deploymentService) {
        this.deploymentService = deploymentService;
    }

    @GetMapping("/deployments")
    @Operation(summary = "List all deployment history across applications")
    public ResponseEntity<PageResponse<DeploymentResponse>> listAll(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return ResponseEntity.ok(deploymentService.listAllDeployments(page, size));
    }

    @GetMapping("/apps/{appId}/deployments")
    @Operation(summary = "List deployment history for an application")
    public ResponseEntity<PageResponse<DeploymentResponse>> listForApp(
            @PathVariable UUID appId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return ResponseEntity.ok(deploymentService.listApplicationDeployments(appId, page, size));
    }

    @PostMapping("/apps/{appId}/deployments")
    @Operation(summary = "Manually record a deployment for an application")
    public ResponseEntity<DeploymentResponse> recordManual(
            @PathVariable UUID appId,
            @Valid @RequestBody ManualDeploymentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deploymentService.recordManualDeployment(appId, request));
    }

    @PatchMapping("/deployments/{deploymentId}/status")
    @Operation(summary = "Manually update a deployment's status")
    public ResponseEntity<DeploymentResponse> updateStatus(
            @PathVariable UUID deploymentId,
            @Valid @RequestBody UpdateDeploymentStatusRequest request
    ) {
        return ResponseEntity.ok(deploymentService.updateDeploymentStatus(deploymentId, request.status(), request.deploymentUrl()));
    }

    public record UpdateDeploymentStatusRequest(
            @NotNull(message = "Deployment status is required")
            DeploymentStatus status,
            String deploymentUrl
    ) {}
}
