package com.ashrithlabs.appstore.integration;

import com.ashrithlabs.appstore.application.repository.ApplicationCategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresTestcontainersIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private ApplicationCategoryRepository categoryRepository;

    @DynamicPropertySource
    static void testProps(DynamicPropertyRegistry registry) {
        registry.add("app.security.jwt.secret", () -> "testcontainers-jwt-secret-key-at-least-32-chars");
        registry.add("app.admin.email", () -> "tc-admin@ashrithlabs.test");
        registry.add("app.admin.password", () -> "StrongPass123!");
        registry.add("app.security.url-validation.resolve-dns", () -> "false");
    }

    @Test
    void flywayMigrationsAndSeededCategoriesWorkOnRealPostgres() {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(5);
    }
}
