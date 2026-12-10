package com.storesaas.subscription.events.infrastructure;

import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.subscription.subscription.application.SubscriptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Consumes {@code business.created.v1} idempotently to provision a tenant trial subscription.
 */
@Component
public class BusinessCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(BusinessCreatedListener.class);
    private static final String EVENT_BUSINESS_CREATED = "business.created.v1";

    private final ObjectMapper objectMapper;
    private final IdempotentEventConsumer idempotentConsumer;
    private final SubscriptionService subscriptionService;

    public BusinessCreatedListener(
            ObjectMapper objectMapper,
            IdempotentEventConsumer idempotentConsumer,
            SubscriptionService subscriptionService) {
        this.objectMapper = objectMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.subscriptionService = subscriptionService;
    }

    @KafkaListener(
            topics = "${subscription.kafka.topics.business:business.events}",
            groupId = "${spring.kafka.consumer.group-id:subscription-service}")
    public void onBusinessEvent(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return;
        }
        JsonNode root = objectMapper.readTree(rawMessage);
        String eventIdText = root.hasNonNull("eventId") ? root.get("eventId").asString() : null;
        String type = root.hasNonNull("type") ? root.get("type").asString() : null;
        String businessId = root.hasNonNull("businessId") ? root.get("businessId").asString() : null;
        if (eventIdText == null || !EVENT_BUSINESS_CREATED.equals(type) || businessId == null || businessId.isBlank()) {
            return;
        }
        String occurredAtText = root.hasNonNull("occurredAt") ? root.get("occurredAt").asString() : null;
        String correlationId = root.hasNonNull("correlationId") ? root.get("correlationId").asString() : null;
        JsonNode payload = root.hasNonNull("payload") ? root.get("payload") : objectMapper.createObjectNode();

        EventEnvelope<JsonNode> envelope = new EventEnvelope<>(
                UUID.fromString(eventIdText),
                type,
                root.hasNonNull("version") ? root.get("version").asInt(1) : 1,
                occurredAtText != null ? Instant.parse(occurredAtText) : Instant.now(),
                businessId,
                correlationId,
                payload);

        idempotentConsumer.consume(envelope, evt -> {
            subscriptionService.startTrialForCurrentTenant();
            log.info("Started trial subscription for business {}", evt.businessId());
        });
    }
}
