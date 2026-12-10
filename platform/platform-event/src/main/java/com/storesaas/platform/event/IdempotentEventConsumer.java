package com.storesaas.platform.event;

import com.storesaas.platform.common.context.CorrelationIdContext;
import com.storesaas.platform.common.context.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Helper for idempotent Kafka consumer execution that deduplicates by {@code eventId}
 * and restores tenant/correlation context around the handler.
 */
public class IdempotentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(IdempotentEventConsumer.class);

    private final ProcessedEventStore processedEventStore;

    public IdempotentEventConsumer(ProcessedEventStore processedEventStore) {
        this.processedEventStore = Objects.requireNonNull(processedEventStore, "processedEventStore must not be null");
    }

    public <T> boolean consume(EventEnvelope<T> envelope, Consumer<EventEnvelope<T>> handler) {
        Objects.requireNonNull(envelope, "envelope must not be null");
        Objects.requireNonNull(handler, "handler must not be null");

        if (!processedEventStore.markIfUnprocessed(envelope.eventId(), envelope.type(), Instant.now())) {
            log.debug("Skipping duplicate event type={} eventId={}", envelope.type(), envelope.eventId());
            return false;
        }

        String previousCorrelation = CorrelationIdContext.getCorrelationId().orElse(null);
        if (envelope.correlationId() != null) {
            CorrelationIdContext.setCorrelationId(envelope.correlationId());
        }
        try (var _ = TenantContext.openScope(envelope.businessId())) {
            handler.accept(envelope);
            return true;
        } finally {
            if (previousCorrelation == null) {
                CorrelationIdContext.clear();
            } else {
                CorrelationIdContext.setCorrelationId(previousCorrelation);
            }
        }
    }
}
