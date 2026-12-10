package com.storesaas.productservice.product.infrastructure;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event payload emitted for {@code product.created.v1}, {@code product.updated.v1}, and {@code product.deleted.v1}.
 */
public record ProductEventPayload(
        UUID productId,
        String name,
        UUID categoryId,
        UUID brandId,
        UUID unitId,
        UUID productTypeId,
        boolean active,
        Instant occurredAt) {
}
