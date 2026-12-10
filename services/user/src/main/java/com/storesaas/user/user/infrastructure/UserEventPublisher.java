package com.storesaas.user.user.infrastructure;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.user.user.domain.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Publishes {@code user.created.v1} and {@code user.disabled.v1} events after transaction commit.
 */
@Component
public class UserEventPublisher {

    public static final String EVENT_USER_CREATED = "user.created.v1";
    public static final String EVENT_USER_DISABLED = "user.disabled.v1";

    private static final Logger log = LoggerFactory.getLogger(UserEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider;
    private final String topic;

    public UserEventPublisher(
            ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider,
            @Value("${user.kafka.topic:user.events}") String topic) {
        this.kafkaEventPublisherProvider = kafkaEventPublisherProvider;
        this.topic = topic;
    }

    public void publishCreated(UserProfile user, List<UUID> branchIds) {
        publish(EVENT_USER_CREATED, user, branchIds);
    }

    public void publishDisabled(UserProfile user, List<UUID> branchIds) {
        publish(EVENT_USER_DISABLED, user, branchIds);
    }

    private void publish(String eventType, UserProfile user, List<UUID> branchIds) {
        KafkaEventPublisher publisher = kafkaEventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for user {}", eventType, user.getId());
            return;
        }
        String businessId = user.getBusinessId() != null
                ? user.getBusinessId()
                : TenantContext.requireBusinessId();
        UserEventPayload payload = new UserEventPayload(
                user.getId(),
                user.getKeycloakUserId(),
                user.getUsername(),
                user.getName(),
                user.getEmail(),
                user.getStatus(),
                branchIds == null ? List.of() : List.copyOf(branchIds),
                Instant.now());
        EventEnvelope<UserEventPayload> envelope = EventEnvelope.of(eventType, 1, businessId, payload);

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
