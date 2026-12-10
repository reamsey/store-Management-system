package com.storesaas.platform.event;

import com.storesaas.platform.common.context.CorrelationIdContext;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.common.util.Guard;

import java.time.Instant;
import java.util.UUID;

/**
 * Standard envelope for all asynchronous domain events published over Kafka.
 */
public record EventEnvelope<T>(
        UUID eventId,
        String type,
        int version,
        Instant occurredAt,
        String businessId,
        String correlationId,
        T payload) {

    public EventEnvelope {
        Guard.requireNonNull(eventId, "eventId");
        type = Guard.requireNonBlank(type, "type");
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1");
        }
        Guard.requireNonNull(occurredAt, "occurredAt");
        Guard.requireNonNull(payload, "payload");
    }

    public static <T> EventEnvelope<T> of(String type, int version, String businessId, T payload) {
        return new EventEnvelope<>(
                UUID.randomUUID(),
                type,
                version,
                Instant.now(),
                businessId,
                CorrelationIdContext.getCorrelationId().orElse(null),
                payload);
    }

    public static <T> EventEnvelope<T> ofCurrentTenant(String type, int version, T payload) {
        return of(type, version, TenantContext.getBusinessId().orElse(null), payload);
    }
}
