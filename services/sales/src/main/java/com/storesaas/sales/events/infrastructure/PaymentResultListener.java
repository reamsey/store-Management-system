package com.storesaas.sales.events.infrastructure;

import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.sales.order.application.SalesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Consumes {@code payment.payment-completed.v1} and {@code payment.payment-failed.v1} to finalize POS sales.
 */
@Component
public class PaymentResultListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentResultListener.class);
    private static final String EVENT_PAYMENT_COMPLETED = "payment.payment-completed.v1";
    private static final String EVENT_PAYMENT_FAILED = "payment.payment-failed.v1";

    private final ObjectMapper objectMapper;
    private final IdempotentEventConsumer idempotentConsumer;
    private final SalesService salesService;

    public PaymentResultListener(
            ObjectMapper objectMapper,
            IdempotentEventConsumer idempotentConsumer,
            SalesService salesService) {
        this.objectMapper = objectMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.salesService = salesService;
    }

    @KafkaListener(
            topics = "${sales.kafka.topics.payment:payment.events}",
            groupId = "${spring.kafka.consumer.group-id:sales-service}")
    public void onPaymentEvent(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return;
        }
        JsonNode root = objectMapper.readTree(rawMessage);
        UUID eventId = uuidOrNull(root, "eventId");
        String type = root.hasNonNull("type") ? root.get("type").asString() : null;
        String businessId = root.hasNonNull("businessId") ? root.get("businessId").asString() : null;
        if (eventId == null || type == null || businessId == null || businessId.isBlank()) {
            return;
        }
        if (!EVENT_PAYMENT_COMPLETED.equals(type) && !EVENT_PAYMENT_FAILED.equals(type)) {
            return;
        }
        String occurredAtText = root.hasNonNull("occurredAt") ? root.get("occurredAt").asString() : null;
        String correlationId = root.hasNonNull("correlationId") ? root.get("correlationId").asString() : null;
        JsonNode payload = root.hasNonNull("payload") ? root.get("payload") : objectMapper.createObjectNode();

        EventEnvelope<JsonNode> envelope = new EventEnvelope<>(
                eventId,
                type,
                root.hasNonNull("version") ? root.get("version").asInt(1) : 1,
                occurredAtText != null ? Instant.parse(occurredAtText) : Instant.now(),
                businessId,
                correlationId,
                payload);

        idempotentConsumer.consume(envelope, evt -> {
            JsonNode p = evt.payload();
            String refType = p.hasNonNull("referenceType") ? p.get("referenceType").asString() : null;
            UUID referenceId = uuidOrNull(p, "referenceId");
            UUID paymentId = uuidOrNull(p, "paymentId");
            if (!"SALE".equalsIgnoreCase(refType) || referenceId == null) {
                return;
            }
            if (EVENT_PAYMENT_COMPLETED.equals(evt.type())) {
                salesService.completeSaleFromPayment(referenceId, paymentId);
                log.info("Completed sale {} on payment {}", referenceId, paymentId);
            } else {
                salesService.cancelSaleFromFailedPayment(referenceId);
                log.info("Cancelled sale {} after failed payment {}", referenceId, paymentId);
            }
        });
    }

    private UUID uuidOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String text = node.get(field).asString("");
        return text.isBlank() ? null : UUID.fromString(text);
    }
}
