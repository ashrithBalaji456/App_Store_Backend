package com.ashrithlabs.appstore.auth.service;

import com.ashrithlabs.appstore.auth.dto.AdminProfileResponse;
import com.ashrithlabs.appstore.auth.dto.AuthResponse;
import com.ashrithlabs.appstore.auth.dto.LoginRequest;
import com.ashrithlabs.appstore.auth.entity.AdminUser;
import com.ashrithlabs.appstore.auth.entity.RefreshToken;
import com.ashrithlabs.appstore.auth.repository.AdminUserRepository;
import com.ashrithlabs.appstore.auth.repository.RefreshTokenRepository;
import com.ashrithlabs.appstore.auth.security.JwtService;
import com.ashrithlabs.appstore.common.exception.UnauthorizedException;
import com.ashrithlabs.appstore.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AdminUserRepository adminUserRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties appProperties;

    public AuthService(
            AdminUserRepository adminUserRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AppProperties appProperties
    ) {
        this.adminUserRepository = adminUserRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.appProperties = appProperties;
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String userAgent) {
        AdminUser admin = adminUserRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!admin.isEnabled() || !passwordEncoder.matches(request.password(), admin.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        Instant now = Instant.now();
        admin.setLastLoginAt(now);
        adminUserRepository.save(admin);

        UUID familyId = UUID.randomUUID();
        IssuedRefreshToken refresh = issueRefreshToken(admin, familyId, userAgent);
        String accessToken = jwtService.generateAccessToken(admin);

        log.info("Administrator authenticated: id={}", admin.getId());
        return new AuthResponse(
                "Bearer",
                accessToken,
                jwtService.calculateAccessTokenExpiry(),
                refresh.rawToken(),
                refresh.entity().getExpiresAt(),
                toProfile(admin)
        );
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(String rawRefreshToken, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is required");
        }

        String hash = hashToken(rawRefreshToken.trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHashWithUser(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        Instant now = Instant.now();
        if (existing.isRevoked()) {
            // Reuse of a revoked refresh token indicates possible compromise: revoke whole token family
            refreshTokenRepository.revokeAllByFamilyId(existing.getFamilyId(), now);
            log.warn("Refresh token reuse detected for adminId={}, revoking token family {}",
                    existing.getAdminUser().getId(), existing.getFamilyId());
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (existing.getExpiresAt().isBefore(now)) {
            existing.setRevoked(true);
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired");
        }

        AdminUser admin = existing.getAdminUser();
        if (!admin.isEnabled()) {
            throw new UnauthorizedException("Administrator account is disabled");
        }

        IssuedRefreshToken rotated = issueRefreshToken(admin, existing.getFamilyId(), userAgent);
        existing.setRevoked(true);
        existing.setRevokedAt(now);
        existing.setReplacedByTokenId(rotated.entity().getId());
        refreshTokenRepository.save(existing);

        String accessToken = jwtService.generateAccessToken(admin);
        return new AuthResponse(
                "Bearer",
                accessToken,
                jwtService.calculateAccessTokenExpiry(),
                rotated.rawToken(),
                rotated.entity().getExpiresAt(),
                toProfile(admin)
        );
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String hash = hashToken(rawRefreshToken.trim());
        refreshTokenRepository.findByTokenHashWithUser(hash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional(readOnly = true)
    public AdminProfileResponse getProfile(UUID adminId) {
        AdminUser admin = adminUserRepository.findById(adminId)
                .orElseThrow(() -> new UnauthorizedException("Administrator not found"));
        return toProfile(admin);
    }

    private IssuedRefreshToken issueRefreshToken(AdminUser admin, UUID familyId, String userAgent) {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken entity = new RefreshToken();
        entity.setAdminUser(admin);
        entity.setTokenHash(hashToken(rawToken));
        entity.setFamilyId(familyId);
        entity.setExpiresAt(Instant.now().plusSeconds(appProperties.getSecurity().getJwt().getRefreshExpirationSeconds()));
        entity.setUserAgent(truncateUserAgent(userAgent));
        RefreshToken saved = refreshTokenRepository.save(entity);
        return new IssuedRefreshToken(rawToken, saved);
    }

    private String hashToken(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private String truncateUserAgent(String userAgent) {
        if (userAgent == null) return null;
        return userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent;
    }

    private AdminProfileResponse toProfile(AdminUser admin) {
        return new AdminProfileResponse(
                admin.getId(),
                admin.getEmail(),
                admin.getDisplayName(),
                admin.getRole(),
                admin.getLastLoginAt(),
                admin.getCreatedAt()
        );
    }

    private record IssuedRefreshToken(String rawToken, RefreshToken entity) {}
}
