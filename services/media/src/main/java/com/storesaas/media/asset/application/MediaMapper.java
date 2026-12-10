package com.storesaas.media.asset.application;

import com.storesaas.media.asset.api.MediaDtos.MediaAssetDto;
import com.storesaas.media.asset.domain.MediaAsset;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MediaMapper {

    @Mapping(target = "downloadUrl", source = "downloadUrl")
    @Mapping(target = "thumbnailDownloadUrl", source = "thumbnailDownloadUrl")
    MediaAssetDto toDto(MediaAsset entity, String downloadUrl, String thumbnailDownloadUrl);
}
