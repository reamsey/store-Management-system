package com.storesaas.referencedata.exchangerate.infrastructure;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;

/**
 * Publishes {@code reference.exchange-rate-changed.v1} events after transaction commit.
 */
@Component
public class ExchangeRateEventPublisher {

    public static final String EVENT_EXCHANGE_RATE_CHANGED = "reference.exchange-rate-changed.v1";

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider;
    private final String topic;

    public ExchangeRateEventPublisher(
            ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider,
            @Value("${reference-data.kafka.topic:reference-data.events}") String topic) {
        this.kafkaEventPublisherProvider = kafkaEventPublisherProvider;
        this.topic = topic;
    }

    public void publishChanged(ExchangeRate rate) {
        KafkaEventPublisher publisher = kafkaEventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for rate {}", EVENT_EXCHANGE_RATE_CHANGED, rate.getId());
            return;
        }
        String businessId = rate.getBusinessId() != null
                ? rate.getBusinessId()
                : TenantContext.requireBusinessId();
        ExchangeRateChangedPayload payload = new ExchangeRateChangedPayload(
                rate.getId(),
                rate.getFromCurrency(),
                rate.getToCurrency(),
                rate.getRate(),
                rate.getEffectiveDate(),
                rate.isActive(),
                Instant.now());
        EventEnvelope<ExchangeRateChangedPayload> envelope =
                EventEnvelope.of(EVENT_EXCHANGE_RATE_CHANGED, 1, businessId, payload);

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publisher.publish(topic, envelope);
                }
            });
        } else {
            publisher.publish(topic, envelope);
        }
    }
}
