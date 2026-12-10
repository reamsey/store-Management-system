package com.storesaas.platform.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Store recording processed Kafka event IDs to guarantee idempotent consumption.
 */
public interface ProcessedEventStore {

    /**
     * Atomically records an event ID if it has not been processed yet.
     *
     * @return {@code true} if newly recorded (proceed with processing), {@code false} if already processed.
     */
    boolean markIfUnprocessed(UUID eventId, String eventType, Instant processedAt);
}
