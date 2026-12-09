package com.ashrithlabs.appstore.webhook.security;

import com.ashrithlabs.appstore.config.AppProperties;
import com.ashrithlabs.appstore.deployment.entity.DeploymentProvider;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class WebhookSignatureVerifier {

    private final AppProperties appProperties;

    public WebhookSignatureVerifier(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public boolean verifyGitHubSignature(byte[] rawBody, String signatureHeader) {
        String secret = appProperties.getGithub().getWebhookSecret();
        if (secret == null || secret.isBlank() || signatureHeader == null || !signatureHeader.startsWith("sha256=")) {
            return false;
        }
        String expectedHex = hmacHex("HmacSHA256", secret, rawBody);
        String providedHex = signatureHeader.substring("sha256=".length()).trim();
        return constantTimeEqualsHex(expectedHex, providedHex);
    }

    public boolean verifyDeploymentSignature(DeploymentProvider provider, byte[] rawBody, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        String trimmed = signatureHeader.trim();
        return switch (provider) {
            case VERCEL -> {
                String secret = appProperties.getWebhooks().getVercelSecret();
                if (secret == null || secret.isBlank()) yield false;
                String expected = hmacHex("HmacSHA1", secret, rawBody);
                yield constantTimeEqualsHex(expected, trimmed);
            }
            case RENDER -> {
                String secret = appProperties.getWebhooks().getRenderSecret();
                if (secret == null || secret.isBlank()) yield false;
                if (trimmed.contains("t=") && trimmed.contains("v1=")) {
                    yield verifyTimestampedHmac(secret, rawBody, trimmed);
                }
                String provided = trimmed.startsWith("sha256=") ? trimmed.substring(7) : trimmed;
                yield constantTimeEqualsHex(hmacHex("HmacSHA256", secret, rawBody), provided);
            }
            case NETLIFY -> {
                String secret = appProperties.getWebhooks().getNetlifySecret();
                if (secret == null || secret.isBlank()) yield false;
                String provided = trimmed.startsWith("sha256=") ? trimmed.substring(7) : trimmed;
                yield constantTimeEqualsHex(hmacHex("HmacSHA256", secret, rawBody), provided);
            }
            case CUSTOM -> {
                String secret = appProperties.getWebhooks().getCustomSecret();
                if (secret == null || secret.isBlank()) yield false;
                String provided = trimmed.startsWith("sha256=") ? trimmed.substring(7) : trimmed;
                yield constantTimeEqualsHex(hmacHex("HmacSHA256", secret, rawBody), provided);
            }
            default -> false;
        };
    }

    private boolean verifyTimestampedHmac(String secret, byte[] rawBody, String header) {
        String timestamp = null;
        String signature = null;
        for (String part : header.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2) {
                if ("t".equals(kv[0])) timestamp = kv[1];
                else if ("v1".equals(kv[0])) signature = kv[1];
            }
        }
        if (timestamp == null || signature == null) {
            return false;
        }
        byte[] signedPayload = (timestamp + "." + new String(rawBody, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
        String expected = hmacHex("HmacSHA256", secret, signedPayload);
        return constantTimeEqualsHex(expected, signature);
    }

    public static String hmacHex(String algorithm, String secret, byte[] payload) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm));
            byte[] rawHmac = mac.doFinal(payload);
            return HexFormat.of().formatHex(rawHmac);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute webhook HMAC", e);
        }
    }

    private boolean constantTimeEqualsHex(String expectedHex, String providedHex) {
        byte[] a = expectedHex.toLowerCase().getBytes(StandardCharsets.UTF_8);
        byte[] b = providedHex.toLowerCase().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }
}
