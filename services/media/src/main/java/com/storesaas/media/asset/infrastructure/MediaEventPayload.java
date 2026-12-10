package com.storesaas.media.asset.infrastructure;

import java.time.Instant;
import java.util.UUID;

public record MediaEventPayload(
        UUID assetId,
        String ownerType,
        UUID ownerId,
        String bucket,
        String objectKey,
        String thumbnailObjectKey,
        String contentType,
        long sizeBytes,
        Instant occurredAt) {
}
