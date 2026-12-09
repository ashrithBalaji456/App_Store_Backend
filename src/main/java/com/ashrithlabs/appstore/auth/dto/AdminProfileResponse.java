package com.ashrithlabs.appstore.auth.dto;

import com.ashrithlabs.appstore.auth.entity.AdminRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Authenticated administrator profile")
public record AdminProfileResponse(
        UUID id,
        String email,
        String displayName,
        AdminRole role,
        Instant lastLoginAt,
        Instant createdAt
) {}
