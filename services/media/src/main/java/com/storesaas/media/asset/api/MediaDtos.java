package com.storesaas.media.asset.api;

import com.storesaas.media.asset.domain.MediaStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class MediaDtos {

    private MediaDtos() {
    }

    public record PresignUploadRequest(
            @NotBlank @Size(max = 64) String ownerType,
            UUID ownerId,
            @NotBlank @Size(max = 255) String filename,
            @NotBlank @Size(max = 120) String contentType,
            @Min(1) long sizeBytes,
            String bucketAlias) {
    }

    public record PresignUploadResponse(
            UUID id,
            String bucket,
            String objectKey,
            String uploadUrl,
            Instant expiresAt) {
    }

    public record DownloadUrlsDto(
            UUID id,
            String downloadUrl,
            String thumbnailDownloadUrl,
            Instant expiresAt) {
    }

    public record MediaAssetDto(
            UUID id,
            String businessId,
            String ownerType,
            UUID ownerId,
            String bucket,
            String objectKey,
            String thumbnailObjectKey,
            String originalFilename,
            String contentType,
            long sizeBytes,
            MediaStatus status,
            String downloadUrl,
            String thumbnailDownloadUrl,
            Instant createdAt,
            Instant updatedAt) {
    }
}
