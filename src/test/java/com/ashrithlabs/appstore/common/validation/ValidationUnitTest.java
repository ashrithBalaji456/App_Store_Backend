package com.ashrithlabs.appstore.common.validation;

import com.ashrithlabs.appstore.common.exception.BadRequestException;
import com.ashrithlabs.appstore.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidationUnitTest {

    private UrlValidationService urlValidationService;
    private VersionValidator versionValidator;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getSecurity().getUrlValidation().setAllowHttp(false);
        props.getSecurity().getUrlValidation().setResolveDns(false);
        urlValidationService = new UrlValidationService(props);
        versionValidator = new VersionValidator();
    }

    @Test
    void urlValidation_allowsValidHttpsUrls() {
        String valid = urlValidationService.validateExternalUrl("https://github.com/ashrith/app/releases/download/v1.0.0/app.apk", "downloadUrl");
        assertThat(valid).startsWith("https://");
    }

    @Test
    void urlValidation_blocksSsrfAndDisallowedSchemes() {
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("http://example.com/file.apk", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("https://localhost:8080/secret", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("https://127.0.0.1/admin", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("https://169.254.169.254/latest/meta-data/", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("https://10.0.0.5/internal", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("https://192.168.1.10/router", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("file:///etc/passwd", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> urlValidationService.validateExternalUrl("https://user:pass@github.com/repo", "downloadUrl"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void versionValidator_validatesSemverAndFlexibleFormats() {
        assertThat(versionValidator.validateAndNormalize("1.0.0")).isEqualTo("1.0.0");
        assertThat(versionValidator.validateAndNormalize("v2.1.0-beta.1")).isEqualTo("v2.1.0-beta.1");
        assertThat(versionValidator.validateAndNormalize("2026.12.02")).isEqualTo("2026.12.02");
        assertThat(versionValidator.validateAndNormalize("build-42")).isEqualTo("build-42");

        assertThatThrownBy(() -> versionValidator.validateAndNormalize("  "))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> versionValidator.validateAndNormalize("1.0..0"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> versionValidator.validateAndNormalize("1.0.0 /bad"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void versionValidator_comparesVersionsCorrectly() {
        assertThat(versionValidator.isUpdateAvailable("1.0.0", "1.0.1")).isTrue();
        assertThat(versionValidator.isUpdateAvailable("1.0.0", "v1.1.0")).isTrue();
        assertThat(versionValidator.isUpdateAvailable("1.0.0-beta.1", "1.0.0")).isTrue();
        assertThat(versionValidator.isUpdateAvailable("1.2.0", "1.1.0")).isFalse();
        assertThat(versionValidator.isUpdateAvailable("1.0.0", "1.0.0")).isFalse();
        assertThat(versionValidator.isUpdateAvailable("2026.01.10", "2026.02.01")).isTrue();
        assertThat(versionValidator.isUpdateAvailable("build-41", "build-42")).isTrue();
    }
}
