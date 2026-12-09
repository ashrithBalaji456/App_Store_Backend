package com.ashrithlabs.appstore.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseUrlEnvironmentPostProcessorTest {

    private final DatabaseUrlEnvironmentPostProcessor processor = new DatabaseUrlEnvironmentPostProcessor();

    @Test
    void convertsRenderPostgresqlUrlWithCredentialsAndDefaultPort() {
        MockEnvironment env = new MockEnvironment();
        env.getPropertySources().addLast(new MapPropertySource("test", Map.of(
                "DATABASE_URL", "postgresql://appuser:p%40ss%2Fword@dpg-abc123-a.oregon-postgres.render.com/appstore_db"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://dpg-abc123-a.oregon-postgres.render.com:5432/appstore_db");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("appuser");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("p@ss/word");
    }

    @Test
    void preservesJdbcUrlAndExplicitCredentials() {
        MockEnvironment env = new MockEnvironment();
        env.getPropertySources().addLast(new MapPropertySource("test", Map.of(
                "DATABASE_URL", "jdbc:postgresql://localhost:5433/appstore"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getPropertySources().contains(DatabaseUrlEnvironmentPostProcessor.PROPERTY_SOURCE_NAME)).isFalse();
    }
}
