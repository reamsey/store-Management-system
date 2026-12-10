package com.storesaas.partner.events.infrastructure;

import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.common.domain.PartnerType;
import com.storesaas.platform.common.context.TenantContext;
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

@Component
public class PartnerEventPublisher {

    public static final String EVENT_PARTNER_CREATED = "partner.created.v1";
    public static final String EVENT_PARTNER_UPDATED = "partner.updated.v1";

    private static final Logger log = LoggerFactory.getLogger(PartnerEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final String topic;

    public PartnerEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            @Value("${partner.kafka.topic:partner.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.topic = topic;
    }

    public void publishCreated(
            String businessId,
            UUID partnerId,
            PartnerType partnerType,
            String code,
            String name,
            String phone,
            String email,
            PartnerStatus status) {
        publish(EVENT_PARTNER_CREATED, businessId, partnerId, partnerType, code, name, phone, email, status);
    }

    public void publishUpdated(
            String businessId,
            UUID partnerId,
            PartnerType partnerType,
            String code,
            String name,
            String phone,
            String email,
            PartnerStatus status) {
        publish(EVENT_PARTNER_UPDATED, businessId, partnerId, partnerType, code, name, phone, email, status);
    }

    private void publish(
            String eventType,
            String businessId,
            UUID partnerId,
            PartnerType partnerType,
            String code,
            String name,
            String phone,
            String email,
            PartnerStatus status) {
        KafkaEventPublisher publisher = publisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for {} {}", eventType, partnerType, partnerId);
            return;
        }
        String tenantId = businessId != null ? businessId : TenantContext.requireBusinessId();
        PartnerEventPayload payload = new PartnerEventPayload(
                partnerId, partnerType, code, name, phone, email, status, Instant.now());
        EventEnvelope<PartnerEventPayload> envelope = EventEnvelope.of(eventType, 1, tenantId, payload);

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
