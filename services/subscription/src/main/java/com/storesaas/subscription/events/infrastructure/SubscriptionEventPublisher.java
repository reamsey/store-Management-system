package com.storesaas.subscription.events.infrastructure;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.subscription.subscription.domain.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;

@Component
public class SubscriptionEventPublisher {

    public static final String EVENT_SUBSCRIPTION_CHANGED = "subscription.changed.v1";
    public static final String EVENT_SUBSCRIPTION_EXPIRING = "subscription.expiring.v1";

    private static final Logger log = LoggerFactory.getLogger(SubscriptionEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final String topic;

    public SubscriptionEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            @Value("${subscription.kafka.topics.subscription:subscription.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.topic = topic;
    }

    public void publishChanged(Subscription subscription) {
        publish(EVENT_SUBSCRIPTION_CHANGED, subscription);
    }

    public void publishExpiring(Subscription subscription) {
        publish(EVENT_SUBSCRIPTION_EXPIRING, subscription);
    }

    private void publish(String eventType, Subscription subscription) {
        KafkaEventPublisher publisher = publisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for subscription {}", eventType, subscription.getId());
            return;
        }
        String businessId = subscription.getBusinessId() != null
                ? subscription.getBusinessId()
                : TenantContext.requireBusinessId();
        SubscriptionEventPayload payload = new SubscriptionEventPayload(
                subscription.getId(),
                businessId,
                subscription.getPlan().getCode(),
                subscription.getStatus(),
                subscription.getCurrentPeriodEnd(),
                subscription.getTrialEndsAt(),
                Instant.now());
        EventEnvelope<SubscriptionEventPayload> envelope = EventEnvelope.of(eventType, 1, businessId, payload);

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
