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
import java.util.regex.Pattern;

/**
 * Streams published release assets through the platform API with SSRF-validated redirects,
 * HTTP Range (206 Partial Content) resume support, and a clean branded Content-Disposition filename
 * so browsers never redirect to GitHub or save generic build filenames like app-debug.apk.
 */
@Service
public class AssetProxyStreamService {

    private static final int MAX_REDIRECTS = 5;
    private static final int STREAM_BUFFER_BYTES = 65_536;
    private static final Duration STREAM_READ_TIMEOUT = Duration.ofMinutes(15);
    private static final Pattern VALID_BYTE_RANGE = Pattern.compile("^bytes=\\d*-\\d*(,\\s*\\d*-\\d*)*$");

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
        return streamAsset(link, null);
    }

    public ResponseEntity<StreamingResponseBody> streamAsset(DownloadLinkResponse link, String rawRangeHeader) {
        String validRange = sanitizeRangeHeader(rawRangeHeader);
        HttpResponse<InputStream> upstream = openValidatedStream(link.downloadUrl(), validRange);
        int status = upstream.statusCode();

        long contentLength = upstream.headers()
                .firstValueAsLong("Content-Length")
                .orElse(status == 200 && link.fileSize() != null && link.fileSize() > 0 ? link.fileSize() : -1L);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(link.fileName(), StandardCharsets.UTF_8)
                        .build()
        );
        headers.setContentType(resolveMediaType(link.fileType(), link.fileName()));
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Accept-Ranges", "bytes");
        // Allow browser download managers to resume interrupted chunks while still revalidating updates.
        headers.setCacheControl("private, no-cache");

        upstream.headers().firstValue("Content-Range")
                .ifPresent(cr -> headers.set("Content-Range", cr));
        upstream.headers().firstValue("ETag")
                .ifPresent(headers::setETag);
        upstream.headers().firstValue("Last-Modified")
                .ifPresent(lm -> headers.set("Last-Modified", lm));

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

        return ResponseEntity.status(status).headers(headers).body(body);
    }

    private HttpResponse<InputStream> openValidatedStream(String initialUrl, String validRange) {
        String currentUrl = urlValidationService.validateExternalUrl(initialUrl, "downloadUrl");

        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(URI.create(currentUrl))
                    .GET()
                    .timeout(STREAM_READ_TIMEOUT)
                    .header("User-Agent", "AshrithStore-Downloader/1.0")
                    .header("Accept", "*/*");
            if (validRange != null) {
                reqBuilder.header(HttpHeaders.RANGE, validRange);
            }
            HttpRequest request = reqBuilder.build();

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

            if (status == HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.value()) {
                closeQuietly(response.body());
                throw new ExternalIntegrationException(
                        HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                        "ASSET_RANGE_NOT_SATISFIABLE",
                        "Requested byte range is outside the asset size"
                );
            }

            if (status != HttpStatus.OK.value() && status != HttpStatus.PARTIAL_CONTENT.value()) {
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

    private static String sanitizeRangeHeader(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        return VALID_BYTE_RANGE.matcher(trimmed).matches() ? trimmed : null;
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
