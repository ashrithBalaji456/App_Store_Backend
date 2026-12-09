package com.ashrithlabs.appstore.common.validation;

import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.config.AppProperties;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;

/**
 * Validates external URLs and prevents SSRF against loopback, private, link-local, and metadata addresses.
 */
@Service
public class UrlValidationService {

    private static final Set<String> BLOCKED_HOSTNAMES = Set.of(
            "localhost",
            "localhost.localdomain",
            "metadata.google.internal",
            "169.254.169.254",
            "0.0.0.0",
            "::1"
    );

    private final AppProperties appProperties;

    public UrlValidationService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String validateOptionalExternalUrl(String rawUrl, String fieldName) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        return validateExternalUrl(rawUrl, fieldName);
    }

    public String validateExternalUrl(String rawUrl, String fieldName) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException(fieldName + " must not be blank");
        }
        String trimmed = rawUrl.trim();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new BadRequestException(fieldName + " is not a valid URL");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        boolean allowHttp = appProperties.getSecurity().getUrlValidation().isAllowHttp();
        if (!"https".equals(scheme) && !(allowHttp && "http".equals(scheme))) {
            String expected = allowHttp ? "http or https" : "https";
            throw new BadRequestException(fieldName + " must use " + expected + " scheme");
        }

        if (uri.getRawUserInfo() != null) {
            throw new BadRequestException(fieldName + " must not contain embedded credentials");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException(fieldName + " must include a valid hostname");
        }

        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (BLOCKED_HOSTNAMES.contains(normalizedHost)
                || normalizedHost.endsWith(".local")
                || normalizedHost.endsWith(".internal")
                || normalizedHost.endsWith(".localhost")) {
            throw new BadRequestException(fieldName + " points to a restricted host");
        }

        if (isLiteralRestrictedIp(normalizedHost)) {
            throw new BadRequestException(fieldName + " points to a restricted IP address");
        }

        if (appProperties.getSecurity().getUrlValidation().isResolveDns()) {
            validateResolvedAddresses(normalizedHost, fieldName);
        }

        return trimmed;
    }

    private void validateResolvedAddresses(String host, String fieldName) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new BadRequestException(fieldName + " hostname could not be resolved");
            }
            for (InetAddress address : addresses) {
                if (isDisallowedAddress(address)) {
                    throw new BadRequestException(fieldName + " resolves to a disallowed private or internal IP");
                }
            }
        } catch (UnknownHostException e) {
            throw new BadRequestException(fieldName + " hostname could not be resolved");
        }
    }

    private boolean isLiteralRestrictedIp(String host) {
        String candidate = host.startsWith("[") && host.endsWith("]")
                ? host.substring(1, host.length() - 1)
                : host;
        // Quick IPv4 or IPv6 literal check without DNS lookup
        if (candidate.matches("^\\d{1,3}(\\.\\d{1,3}){3}$") || candidate.contains(":")) {
            try {
                InetAddress addr = InetAddress.getByName(candidate);
                return isDisallowedAddress(addr);
            } catch (UnknownHostException ignored) {
                return true;
            }
        }
        return false;
    }

    private boolean isDisallowedAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = addr.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            // 100.64.0.0/10 (Carrier-grade NAT), 169.254.0.0/16 (Link-local/Cloud metadata), 0.0.0.0/8
            if (b0 == 0 || (b0 == 100 && b1 >= 64 && b1 <= 127) || (b0 == 169 && b1 == 254)) {
                return true;
            }
        } else if (bytes.length == 16) {
            int b0 = bytes[0] & 0xFF;
            // fc00::/7 Unique local IPv6
            if ((b0 & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }
}
