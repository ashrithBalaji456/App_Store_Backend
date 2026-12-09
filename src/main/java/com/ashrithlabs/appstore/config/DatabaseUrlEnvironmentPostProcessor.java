package com.ashrithlabs.appstore.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Converts cloud provider PostgreSQL URLs (e.g. Render's {@code postgresql://user:pass@host:port/db})
 * into JDBC datasource properties while preserving explicit {@code jdbc:postgresql://} configuration.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String PROPERTY_SOURCE_NAME = "renderDatabaseUrlOverride";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String rawUrl = environment.getProperty("DATABASE_URL");
        if (!StringUtils.hasText(rawUrl)) {
            rawUrl = environment.getProperty("spring.datasource.url");
        }
        if (!StringUtils.hasText(rawUrl)) {
            return;
        }

        String trimmed = rawUrl.trim();
        if (!trimmed.startsWith("postgres://") && !trimmed.startsWith("postgresql://")) {
            return;
        }

        String normalizedScheme = trimmed.startsWith("postgres://")
                ? "postgresql://" + trimmed.substring("postgres://".length())
                : trimmed;

        URI uri = URI.create(normalizedScheme);
        String host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            return;
        }

        int port = uri.getPort() > 0 ? uri.getPort() : 5432;
        String path = uri.getPath() != null ? uri.getPath() : "";
        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                .append(host)
                .append(':')
                .append(port)
                .append(path);
        if (StringUtils.hasText(uri.getRawQuery())) {
            jdbcUrl.append('?').append(uri.getRawQuery());
        }

        Map<String, Object> overrides = new HashMap<>();
        overrides.put("spring.datasource.url", jdbcUrl.toString());

        String userInfo = uri.getRawUserInfo();
        if (StringUtils.hasText(userInfo)) {
            int colonIdx = userInfo.indexOf(':');
            String username = colonIdx >= 0 ? userInfo.substring(0, colonIdx) : userInfo;
            String password = colonIdx >= 0 ? userInfo.substring(colonIdx + 1) : "";

            if (!StringUtils.hasText(environment.getProperty("DATABASE_USERNAME")) && StringUtils.hasText(username)) {
                overrides.put("spring.datasource.username", URLDecoder.decode(username, StandardCharsets.UTF_8));
            }
            if (!StringUtils.hasText(environment.getProperty("DATABASE_PASSWORD")) && StringUtils.hasText(password)) {
                overrides.put("spring.datasource.password", URLDecoder.decode(password, StandardCharsets.UTF_8));
            }
        }

        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, overrides));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
