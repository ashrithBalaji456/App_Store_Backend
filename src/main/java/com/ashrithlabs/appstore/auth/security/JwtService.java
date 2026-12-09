package com.ashrithlabs.appstore.auth.security;

import com.ashrithlabs.appstore.auth.entity.AdminUser;
import com.ashrithlabs.appstore.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final AppProperties appProperties;
    private SecretKey signingKey;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    void init() {
        String secret = appProperties.getSecurity().getJwt().getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET must be configured with at least 32 characters (256 bits)");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET must be at least 32 bytes (256 bits) for HMAC-SHA256");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(AdminUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(appProperties.getSecurity().getJwt().getAccessExpirationSeconds());
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(appProperties.getSecurity().getJwt().getIssuer())
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public Instant calculateAccessTokenExpiry() {
        return Instant.now().plusSeconds(appProperties.getSecurity().getJwt().getAccessExpirationSeconds());
    }

    public Claims parseAndValidateAccessToken(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(appProperties.getSecurity().getJwt().getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String type = claims.get("type", String.class);
        if (!"access".equals(type)) {
            throw new JwtException("Invalid token type");
        }
        return claims;
    }
}
