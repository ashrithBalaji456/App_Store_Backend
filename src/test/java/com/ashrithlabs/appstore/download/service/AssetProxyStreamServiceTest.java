package com.ashrithlabs.appstore.download.service;

import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import com.ashrithlabs.appstore.common.model.Platform;
import com.ashrithlabs.appstore.common.validation.UrlValidationService;
import com.ashrithlabs.appstore.download.dto.DownloadDtos.DownloadLinkResponse;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AssetProxyStreamServiceTest {

    private MockWebServer mockWebServer;
    private UrlValidationService urlValidationService;
    private AssetProxyStreamService streamService;

    @BeforeEach
    void setUp() throws Exception {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        urlValidationService = mock(UrlValidationService.class);
        when(urlValidationService.validateExternalUrl(anyString(), anyString()))
                .thenAnswer(inv -> inv.getArgument(0));
        streamService = new AssetProxyStreamService(urlValidationService);
    }

    @AfterEach
    void tearDown() throws Exception {
        mockWebServer.shutdown();
    }

    @Test
    void streamsFullAssetWithResumeHeaders() throws Exception {
        byte[] payload = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".getBytes(StandardCharsets.UTF_8);
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Length", payload.length)
                .setHeader("ETag", "\"apk-v1\"")
                .setBody(new okio.Buffer().write(payload)));

        DownloadLinkResponse link = sampleLink(mockWebServer.url("/release/app-debug.apk").toString(), payload.length);
        ResponseEntity<StreamingResponseBody> response = streamService.streamAsset(link, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst("Accept-Ranges")).isEqualTo("bytes");
        assertThat(response.getHeaders().getETag()).isEqualTo("\"apk-v1\"");
        assertThat(response.getHeaders().getContentDisposition().getFilename())
                .isEqualTo("railway-tracking-v1.0.1.apk");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        response.getBody().writeTo(out);
        assertThat(out.toByteArray()).isEqualTo(payload);
    }

    @Test
    void forwardsRangeAcrossRedirectAndReturns206PartialContent() throws Exception {
        String cdnUrl = mockWebServer.url("/cdn/object.apk").toString();
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(302)
                .setHeader("Location", cdnUrl));
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Range", "bytes 10-19/36")
                .setHeader("Content-Length", "10")
                .setHeader("ETag", "\"apk-v1\"")
                .setBody("ABCDEFGHIJ"));

        DownloadLinkResponse link = sampleLink(mockWebServer.url("/github/release.apk").toString(), 36L);
        ResponseEntity<StreamingResponseBody> response = streamService.streamAsset(link, "bytes=10-19");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PARTIAL_CONTENT);
        assertThat(response.getHeaders().getFirst("Content-Range")).isEqualTo("bytes 10-19/36");
        assertThat(response.getHeaders().getContentLength()).isEqualTo(10L);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        response.getBody().writeTo(out);
        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo("ABCDEFGHIJ");

        RecordedRequest firstHop = mockWebServer.takeRequest();
        RecordedRequest secondHop = mockWebServer.takeRequest();
        assertThat(firstHop.getHeader("Range")).isEqualTo("bytes=10-19");
        assertThat(secondHop.getHeader("Range")).isEqualTo("bytes=10-19");
        verify(urlValidationService, times(2)).validateExternalUrl(anyString(), anyString());
    }

    @Test
    void dropsMalformedRangeHeader() throws Exception {
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

        DownloadLinkResponse link = sampleLink(mockWebServer.url("/release.apk").toString(), 2L);
        streamService.streamAsset(link, "invalid-range-header");

        RecordedRequest req = mockWebServer.takeRequest();
        assertThat(req.getHeader("Range")).isNull();
    }

    private DownloadLinkResponse sampleLink(String url, long size) {
        return new DownloadLinkResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "railway-tracking",
                UUID.randomUUID(),
                "1.0.1",
                "railway-tracking-v1.0.1.apk",
                AssetFileType.APK,
                Platform.ANDROID,
                size,
                null,
                url
        );
    }
}
