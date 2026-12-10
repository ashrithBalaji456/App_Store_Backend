package com.ashrithlabs.appstore.download.service;

import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.entity.AssetFileType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DownloadNamingUnitTest {

    @Test
    void replacesGenericBuildFileNamesWithAppAndVersion() {
        ApplicationAsset asset = new ApplicationAsset();
        asset.setFileName("app-debug.apk");
        asset.setFileType(AssetFileType.APK);

        String resolved = DownloadService.resolveDownloadFileName("daily-planner", "1.0.3", asset);
        assertThat(resolved).isEqualTo("daily-planner-v1.0.3.apk");
    }

    @Test
    void avoidsDuplicateVersionPrefix() {
        ApplicationAsset asset = new ApplicationAsset();
        asset.setFileName("app-release.apk");
        asset.setFileType(AssetFileType.APK);

        String resolved = DownloadService.resolveDownloadFileName("smart-sleep-timer", "v1.0.0", asset);
        assertThat(resolved).isEqualTo("smart-sleep-timer-v1.0.0.apk");
    }

    @Test
    void preservesCustomAppSpecificFileNames() {
        ApplicationAsset asset = new ApplicationAsset();
        asset.setFileName("focus-timer-1.0.0.apk");
        asset.setFileType(AssetFileType.APK);

        String resolved = DownloadService.resolveDownloadFileName("focus-timer", "1.0.0", asset);
        assertThat(resolved).isEqualTo("focus-timer-1.0.0.apk");
    }
}
