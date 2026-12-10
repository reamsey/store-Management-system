package com.storesaas.notification.events.infrastructure;

import com.storesaas.notification.inbox.application.NotificationService;
import com.storesaas.notification.inbox.domain.NotificationSeverity;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Idempotently consumes stock-low, payment, and subscription Kafka events to create tenant notifications.
 */
@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private static final String EVENT_STOCK_LOW = "inventory.stock-low.v1";
    private static final String EVENT_PAYMENT_COMPLETED = "payment.payment-completed.v1";
    private static final String EVENT_PAYMENT_FAILED = "payment.payment-failed.v1";
    private static final String EVENT_SUBSCRIPTION_CHANGED = "subscription.changed.v1";
    private static final String EVENT_SUBSCRIPTION_EXPIRING = "subscription.expiring.v1";

    private final ObjectMapper objectMapper;
    private final IdempotentEventConsumer idempotentConsumer;
    private final NotificationService notificationService;

    public NotificationEventListener(
            ObjectMapper objectMapper,
            IdempotentEventConsumer idempotentConsumer,
            NotificationService notificationService) {
        this.objectMapper = objectMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = "${notification.kafka.topics.inventory:inventory.events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}")
    public void onInventoryEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null || !EVENT_STOCK_LOW.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID productId = uuidOrNull(payload, "productId");
            String available = textOrDefault(payload, "available", "0");
            String reorderLevel = textOrDefault(payload, "reorderLevel", "0");
            notificationService.recordAndDispatch(
                    EVENT_STOCK_LOW,
                    "STORE_OWNER",
                    null,
                    "Low Stock Alert",
                    "Product " + productId + " dropped to available=" + available + " (reorder level=" + reorderLevel + ")",
                    NotificationSeverity.WARNING,
                    "PRODUCT",
                    productId);
        });
    }

    @KafkaListener(
            topics = "${notification.kafka.topics.payment:payment.events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}")
    public void onPaymentEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_PAYMENT_COMPLETED.equals(envelope.type()) && !EVENT_PAYMENT_FAILED.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID paymentId = uuidOrNull(payload, "paymentId");
            String amount = textOrDefault(payload, "amount", "0.00");
            String currency = textOrDefault(payload, "currency", "USD");
            if (EVENT_PAYMENT_FAILED.equals(evt.type())) {
                String reason = textOrDefault(payload, "failureReason", "Payment failed");
                notificationService.recordAndDispatch(
                        EVENT_PAYMENT_FAILED,
                        "STORE_OWNER",
                        null,
                        "Payment Failed",
                        "Payment of " + amount + " " + currency + " failed: " + reason,
                        NotificationSeverity.CRITICAL,
                        "PAYMENT",
                        paymentId);
            } else {
                notificationService.recordAndDispatch(
                        EVENT_PAYMENT_COMPLETED,
                        "CASHIER",
                        null,
                        "Payment Received",
                        "Payment of " + amount + " " + currency + " completed.",
                        NotificationSeverity.INFO,
                        "PAYMENT",
                        paymentId);
            }
        });
    }

    @KafkaListener(
            topics = "${notification.kafka.topics.subscription:subscription.events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}")
    public void onSubscriptionEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_SUBSCRIPTION_CHANGED.equals(envelope.type()) && !EVENT_SUBSCRIPTION_EXPIRING.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID subId = uuidOrNull(payload, "subscriptionId");
            String planCode = textOrDefault(payload, "planCode", "UNKNOWN");
            String status = textOrDefault(payload, "status", "ACTIVE");
            if (EVENT_SUBSCRIPTION_EXPIRING.equals(evt.type())) {
                notificationService.recordAndDispatch(
                        EVENT_SUBSCRIPTION_EXPIRING,
                        "STORE_OWNER",
                        null,
                        "Subscription Expiring Soon",
                        "Your " + planCode + " subscription (" + status + ") is expiring soon.",
                        NotificationSeverity.WARNING,
                        "SUBSCRIPTION",
                        subId);
            } else {
                notificationService.recordAndDispatch(
                        EVENT_SUBSCRIPTION_CHANGED,
                        "STORE_OWNER",
                        null,
                        "Subscription Updated",
                        "Subscription changed to plan " + planCode + " (" + status + ").",
                        NotificationSeverity.INFO,
                        "SUBSCRIPTION",
                        subId);
            }
        });
    }

    private EventEnvelope<JsonNode> parseEnvelope(String rawMessage) {
        try {
            if (rawMessage == null || rawMessage.isBlank()) {
                return null;
            }
            JsonNode root = objectMapper.readTree(rawMessage);
            UUID eventId = uuidOrNull(root, "eventId");
            String type = textOrNull(root, "type");
            if (eventId == null || type == null) {
                return null;
            }
            int version = root.hasNonNull("version") ? root.get("version").asInt(1) : 1;
            String businessId = textOrNull(root, "businessId");
            String correlationId = textOrNull(root, "correlationId");
            String occurredAtText = textOrNull(root, "occurredAt");
            JsonNode payload = root.get("payload");
            if (payload == null || payload.isNull()) {
                payload = objectMapper.createObjectNode();
            }
            return new EventEnvelope<>(
                    eventId,
                    type,
                    version,
                    occurredAtText != null ? Instant.parse(occurredAtText) : Instant.now(),
                    businessId,
                    correlationId,
                    payload);
        } catch (Exception ex) {
            log.warn("Ignoring malformed Kafka message in notification listener: {}", ex.getMessage());
            return null;
        }
    }

    private UUID uuidOrNull(JsonNode node, String field) {
        String text = textOrNull(node, field);
        return text != null ? UUID.fromString(text) : null;
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String text = node.get(field).asString("");
        return text.isBlank() ? null : text;
    }

    private String textOrDefault(JsonNode node, String field, String fallback) {
        String text = textOrNull(node, field);
        return text != null ? text : fallback;
    }
}
