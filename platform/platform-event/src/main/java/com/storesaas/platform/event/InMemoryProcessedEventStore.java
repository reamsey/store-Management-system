package com.storesaas.platform.event;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory {@link ProcessedEventStore} suitable for unit tests or stateless single-instance testing.
 */
public class InMemoryProcessedEventStore implements ProcessedEventStore {

    private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();

    @Override
    public boolean markIfUnprocessed(UUID eventId, String eventType, Instant processedAt) {
        return processedEventIds.add(eventId);
    }

    public int size() {
        return processedEventIds.size();
    }
}
