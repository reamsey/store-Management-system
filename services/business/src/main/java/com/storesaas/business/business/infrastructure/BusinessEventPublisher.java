package com.storesaas.business.business.infrastructure;

import com.storesaas.business.branch.domain.Branch;
import com.storesaas.business.business.domain.Business;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.UUID;

/**
 * Publishes business and branch lifecycle events after transaction commit.
 */
@Component
public class BusinessEventPublisher {

    public static final String EVENT_BUSINESS_CREATED = "business.created.v1";
    public static final String EVENT_BUSINESS_SUSPENDED = "business.suspended.v1";
    public static final String EVENT_BUSINESS_ACTIVATED = "business.activated.v1";
    public static final String EVENT_BRANCH_CREATED = "branch.created.v1";

    private static final Logger log = LoggerFactory.getLogger(BusinessEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider;
    private final String topic;

    public BusinessEventPublisher(
            ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider,
            @Value("${business.kafka.topic:business.events}") String topic) {
        this.kafkaEventPublisherProvider = kafkaEventPublisherProvider;
        this.topic = topic;
    }

    public void publishBusinessCreated(Business business, UUID defaultBranchId) {
        publishBusiness(EVENT_BUSINESS_CREATED, business, defaultBranchId);
    }

    public void publishBusinessSuspended(Business business) {
        publishBusiness(EVENT_BUSINESS_SUSPENDED, business, null);
    }

    public void publishBusinessActivated(Business business) {
        publishBusiness(EVENT_BUSINESS_ACTIVATED, business, null);
    }

    public void publishBranchCreated(Branch branch) {
        KafkaEventPublisher publisher = kafkaEventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for branch {}", EVENT_BRANCH_CREATED, branch.getId());
            return;
        }
        BranchCreatedPayload payload = new BranchCreatedPayload(
                branch.getId(),
                branch.getCode(),
                branch.getName(),
                branch.isHeadquarters(),
                branch.getStatus(),
                Instant.now());
        send(publisher, EventEnvelope.of(EVENT_BRANCH_CREATED, 1, branch.getBusinessId(), payload));
    }

    private void publishBusiness(String eventType, Business business, UUID defaultBranchId) {
        KafkaEventPublisher publisher = kafkaEventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for business {}", eventType, business.getBusinessId());
            return;
        }
        BusinessEventPayload payload = new BusinessEventPayload(
                business.getId(),
                business.getBusinessId(),
                business.getName(),
                business.getDefaultCurrency(),
                business.getStatus(),
                business.getOwnerUserId(),
                business.getOwnerName(),
                business.getOwnerEmail(),
                defaultBranchId,
                Instant.now());
        send(publisher, EventEnvelope.of(eventType, 1, business.getBusinessId(), payload));
    }

    private void send(KafkaEventPublisher publisher, EventEnvelope<?> envelope) {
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
