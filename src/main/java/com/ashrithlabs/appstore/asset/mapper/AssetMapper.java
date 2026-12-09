package com.ashrithlabs.appstore.asset.mapper;

import com.ashrithlabs.appstore.asset.dto.AssetResponse;
import com.ashrithlabs.appstore.asset.entity.ApplicationAsset;
import org.springframework.stereotype.Component;

@Component
public class AssetMapper {

    public AssetResponse toResponse(ApplicationAsset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getVersion().getId(),
                asset.getFileName(),
                asset.getFileType(),
                asset.getPlatform(),
                asset.getFileSize(),
                asset.getDownloadUrl(),
                asset.getStorageProvider(),
                asset.getSha256Checksum(),
                asset.getDownloadCount(),
                asset.getCreatedAt(),
                asset.getUpdatedAt()
        );
    }
}
