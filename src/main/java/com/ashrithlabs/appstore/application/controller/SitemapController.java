package com.ashrithlabs.appstore.application.controller;

import com.ashrithlabs.appstore.application.entity.Application;
import com.ashrithlabs.appstore.application.entity.ApplicationStatus;
import com.ashrithlabs.appstore.application.repository.ApplicationRepository;
import com.ashrithlabs.appstore.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public Storefront", description = "SEO sitemap generation")
public class SitemapController {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

    private final ApplicationRepository applicationRepository;
    private final AppProperties appProperties;

    public SitemapController(ApplicationRepository applicationRepository, AppProperties appProperties) {
        this.applicationRepository = applicationRepository;
        this.appProperties = appProperties;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @Operation(summary = "Generate XML sitemap of public storefront routes and published applications")
    public ResponseEntity<String> getSitemap() {
        String baseUrl = appProperties.getPlatform().getBaseUrl().replaceAll("/+$", "");
        List<Application> published = applicationRepository.findByStatusOrderByPublishedAtDesc(ApplicationStatus.PUBLISHED);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        appendUrl(xml, baseUrl + "/", "1.0", "daily", null);
        appendUrl(xml, baseUrl + "/explore", "0.9", "daily", null);
        appendUrl(xml, baseUrl + "/categories", "0.8", "weekly", null);
        appendUrl(xml, baseUrl + "/updates", "0.8", "daily", null);

        for (Application app : published) {
            String lastmod = app.getUpdatedAt() != null ? ISO_DATE.format(app.getUpdatedAt()) : null;
            appendUrl(xml, baseUrl + "/apps/" + escapeXml(app.getSlug()), "0.9", "weekly", lastmod);
        }

        xml.append("</urlset>\n");
        return ResponseEntity.ok(xml.toString());
    }

    private void appendUrl(StringBuilder xml, String loc, String priority, String changefreq, String lastmod) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escapeXml(loc)).append("</loc>\n");
        if (lastmod != null) {
            xml.append("    <lastmod>").append(lastmod).append("</lastmod>\n");
        }
        xml.append("    <changefreq>").append(changefreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private String escapeXml(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
