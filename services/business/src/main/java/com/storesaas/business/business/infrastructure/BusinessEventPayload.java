package com.storesaas.business.business.infrastructure;

import com.storesaas.business.business.domain.BusinessStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Event payload emitted for {@code business.created.v1}, {@code business.suspended.v1}, and {@code business.activated.v1}.
 */
public record BusinessEventPayload(
        UUID businessRecordId,
        String businessId,
        String name,
        String defaultCurrency,
        BusinessStatus status,
        String ownerUserId,
        String ownerName,
        String ownerEmail,
        UUID defaultBranchId,
        Instant occurredAt) {
}
