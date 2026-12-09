package com.ashrithlabs.appstore.version.mapper;

import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import com.ashrithlabs.appstore.asset.mapper.AssetMapper;
import com.ashrithlabs.appstore.version.dto.ReleaseNotesResponse;
import com.ashrithlabs.appstore.version.dto.VersionResponse;
import com.ashrithlabs.appstore.version.entity.ApplicationVersion;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class VersionMapper {

    private final AssetMapper assetMapper;

    public VersionMapper(AssetMapper assetMapper) {
        this.assetMapper = assetMapper;
    }

    public VersionResponse toResponse(ApplicationVersion version, List<ApplicationAsset> assets) {
        UUID currentPublishedId = version.getApplication().getCurrentPublishedVersionId();
        boolean isCurrent = currentPublishedId != null && currentPublishedId.equals(version.getId());
        List<AssetResponse> assetResponses = assets.stream().map(assetMapper::toResponse).toList();
        return new VersionResponse(
                version.getId(),
                version.getApplication().getId(),
                version.getVersionNumber(),
                version.getReleaseName(),
                version.getReleaseNotes(),
                version.getReleaseDate(),
                version.getMinimumSupportedVersion(),
                version.getStatus(),
                isCurrent,
                version.getGithubReleaseUrl(),
                version.getGithubReleaseTag(),
                version.getSourceVersionId(),
                version.getCreatedAt(),
                version.getUpdatedAt(),
                version.getPublishedAt(),
                assetResponses
        );
    }

    public ReleaseNotesResponse toReleaseNotesResponse(ApplicationVersion version) {
        return new ReleaseNotesResponse(
                version.getId(),
                version.getVersionNumber(),
                version.getReleaseName(),
                version.getReleaseNotes(),
                version.getReleaseDate(),
                version.getPublishedAt()
        );
    }
}
