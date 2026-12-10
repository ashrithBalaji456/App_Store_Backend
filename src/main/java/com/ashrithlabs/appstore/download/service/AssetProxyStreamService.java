package com.ashrithlabs.appstore.download.service;

import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import com.ashrithlabs.appstore.common.exception.ExternalIntegrationException;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.download.dto.DownloadDtos.DownloadLinkResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Streams published release assets through the platform API with SSRF-validated redirects
 * and a clean branded Content-Disposition filename so browsers never redirect to GitHub or save
 * generic build filenames like app-debug.apk.
 */
@Service
public class AssetProxyStreamService {

    private static final int MAX_REDIRECTS = 5;
    private static final int STREAM_BUFFER_BYTES = 32_768;

    private final UrlValidationService urlValidationService;
    private final HttpClient httpClient;

    public AssetProxyStreamService(UrlValidationService urlValidationService) {
        this.urlValidationService = urlValidationService;
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public ResponseEntity<StreamingResponseBody> streamAsset(DownloadLinkResponse link) {
        HttpResponse<InputStream> upstream = openValidatedStream(link.downloadUrl());

        long contentLength = upstream.headers()
                .firstValueAsLong("Content-Length")
                .orElse(link.fileSize() != null && link.fileSize() > 0 ? link.fileSize() : -1L);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(link.fileName(), StandardCharsets.UTF_8)
                        .build()
        );
        headers.setContentType(resolveMediaType(link.fileType(), link.fileName()));
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("private, no-store");
        if (contentLength >= 0) {
            headers.setContentLength(contentLength);
        }

        InputStream upstreamBody = upstream.body();
        StreamingResponseBody body = outputStream -> {
            try (InputStream in = upstreamBody) {
                byte[] buffer = new byte[STREAM_BUFFER_BYTES];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
                outputStream.flush();
            }
        };

        return ResponseEntity.ok().headers(headers).body(body);
    }

    private HttpResponse<InputStream> openValidatedStream(String initialUrl) {
        String currentUrl = urlValidationService.validateExternalUrl(initialUrl, "downloadUrl");

        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(currentUrl))
                    .GET()
                    .timeout(Duration.ofSeconds(30))
                    .header("User-Agent", "AshrithStore-Downloader/1.0")
                    .header("Accept", "*/*")
                    .build();

            HttpResponse<InputStream> response;
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new ExternalIntegrationException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "ASSET_STREAM_INTERRUPTED",
                        "Asset download was interrupted",
                        ex
                );
            } catch (IOException ex) {
                throw new ExternalIntegrationException(
                        HttpStatus.BAD_GATEWAY,
                        "ASSET_STREAM_FAILED",
                        "Failed to fetch downloadable asset: " + ex.getMessage(),
                        ex
                );
            }

            int status = response.statusCode();
            if (isRedirect(status)) {
                closeQuietly(response.body());
                String location = response.headers().firstValue("Location").orElse(null);
                if (location == null || location.isBlank()) {
                    throw new ExternalIntegrationException(
                            HttpStatus.BAD_GATEWAY,
                            "ASSET_REDIRECT_INVALID",
                            "Upstream download returned an empty redirect location"
                    );
                }
                URI resolved = URI.create(currentUrl).resolve(location.trim());
                currentUrl = urlValidationService.validateExternalUrl(resolved.toString(), "downloadUrl");
                continue;
            }

            if (status < 200 || status >= 300) {
                closeQuietly(response.body());
                throw new ExternalIntegrationException(
                        HttpStatus.BAD_GATEWAY,
                        "ASSET_UPSTREAM_ERROR",
                        "Upstream asset server returned HTTP " + status
                );
            }

            return response;
        }

        throw new ExternalIntegrationException(
                HttpStatus.BAD_GATEWAY,
                "ASSET_TOO_MANY_REDIRECTS",
                "Asset download exceeded maximum redirect hops"
        );
    }

    private static boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    private static void closeQuietly(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static MediaType resolveMediaType(AssetFileType fileType, String fileName) {
        String lower = fileName != null ? fileName.toLowerCase(Locale.ROOT) : "";
        if (fileType == AssetFileType.APK || lower.endsWith(".apk")) {
            return MediaType.parseMediaType("application/vnd.android.package-archive");
        }
        if (fileType == AssetFileType.ZIP || lower.endsWith(".zip")) {
            return MediaType.parseMediaType("application/zip");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
