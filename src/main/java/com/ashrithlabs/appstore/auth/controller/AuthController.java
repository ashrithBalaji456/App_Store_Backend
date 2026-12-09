package com.ashrithlabs.appstore.auth.controller;

import com.ashrithlabs.appstore.auth.dto.AdminProfileResponse;
import com.ashrithlabs.appstore.auth.dto.AuthResponse;
import com.ashrithlabs.appstore.auth.dto.LoginRequest;
import com.ashrithlabs.appstore.auth.dto.RefreshTokenRequest;
import com.ashrithlabs.appstore.auth.security.AdminUserPrincipal;
import com.ashrithlabs.appstore.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Administrator login, token rotation, logout, and profile")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Administrator login", description = "Authenticates an administrator with email and password and issues JWT access and refresh tokens.")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        String userAgent = servletRequest.getHeader(HttpHeaders.USER_AGENT);
        return ResponseEntity.ok(authService.login(request, userAgent));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token", description = "Exchanges a valid refresh token for a new access token and a rotated refresh token.")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest servletRequest
    ) {
        String userAgent = servletRequest.getHeader(HttpHeaders.USER_AGENT);
        return ResponseEntity.ok(authService.refresh(request.refreshToken(), userAgent));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout administrator", description = "Revokes the provided refresh token.")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(
            summary = "Get current administrator profile",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<AdminProfileResponse> me(@AuthenticationPrincipal AdminUserPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getId()));
    }
}
