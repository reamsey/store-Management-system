package com.storesaas.reporting.events.infrastructure;

import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.reporting.dashboard.application.ReportingService;
import com.storesaas.reporting.dashboard.application.ReportingService.PurchaseLineInput;
import com.storesaas.reporting.dashboard.application.ReportingService.SaleLineInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Idempotently projects sales, purchase, inventory, and payment Kafka events into reporting read models.
 */
@Component
public class ReportingEventListener {

    private static final Logger log = LoggerFactory.getLogger(ReportingEventListener.class);

    private static final String EVENT_SALE_COMPLETED = "sales.sale-completed.v1";
    private static final String EVENT_SALE_RETURN = "sales.return-created.v1";
    private static final String EVENT_GOODS_RECEIVED = "purchase.goods-received.v1";
    private static final String EVENT_PURCHASE_RETURN = "purchase.return-created.v1";
    private static final String EVENT_STOCK_CHANGED = "inventory.stock-changed.v1";
    private static final String EVENT_STOCK_LOW = "inventory.stock-low.v1";
    private static final String EVENT_PAYMENT_COMPLETED = "payment.payment-completed.v1";
    private static final String EVENT_REFUND_COMPLETED = "payment.refund-completed.v1";

    private final ObjectMapper objectMapper;
    private final IdempotentEventConsumer idempotentConsumer;
    private final ReportingService reportingService;

    public ReportingEventListener(
            ObjectMapper objectMapper,
            IdempotentEventConsumer idempotentConsumer,
            ReportingService reportingService) {
        this.objectMapper = objectMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.reportingService = reportingService;
    }

    @KafkaListener(
            topics = "${reporting.kafka.topics.sales:sales.events}",
            groupId = "${spring.kafka.consumer.group-id:reporting-service}")
    public void onSalesEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_SALE_COMPLETED.equals(envelope.type()) && !EVENT_SALE_RETURN.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID branchId = uuidOrNull(payload, "branchId");
            String currency = textOrNull(payload, "currency");
            Instant occurredAt = instantOrDefault(payload, "occurredAt", evt.occurredAt());
            List<SaleLineInput> lines = parseSaleLines(payload.get("lines"));

            if (EVENT_SALE_COMPLETED.equals(evt.type())) {
                reportingService.applySaleCompleted(
                        branchId,
                        textOrNull(payload, "cashierId"),
                        currency,
                        decimalOrZero(payload, "totalAmount"),
                        decimalOrZero(payload, "discountTotal"),
                        decimalOrZero(payload, "taxAmount"),
                        lines,
                        occurredAt);
            } else {
                reportingService.applySaleReturn(
                        branchId,
                        currency,
                        decimalOrZero(payload, "refundTotal"),
                        lines,
                        occurredAt);
            }
        });
    }

    @KafkaListener(
            topics = "${reporting.kafka.topics.purchase:purchase.events}",
            groupId = "${spring.kafka.consumer.group-id:reporting-service}")
    public void onPurchaseEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_GOODS_RECEIVED.equals(envelope.type()) && !EVENT_PURCHASE_RETURN.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID branchId = uuidOrNull(payload, "branchId");
            Instant occurredAt = instantOrDefault(payload, "occurredAt", evt.occurredAt());
            List<PurchaseLineInput> lines = parsePurchaseLines(payload.get("lines"));
            if (EVENT_GOODS_RECEIVED.equals(evt.type())) {
                reportingService.applyPurchaseReceipt(branchId, lines, occurredAt);
            } else {
                reportingService.applyPurchaseReturn(branchId, lines, occurredAt);
            }
        });
    }

    @KafkaListener(
            topics = "${reporting.kafka.topics.inventory:inventory.events}",
            groupId = "${spring.kafka.consumer.group-id:reporting-service}")
    public void onInventoryEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_STOCK_CHANGED.equals(envelope.type()) && !EVENT_STOCK_LOW.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            UUID locationId = uuidOrNull(payload, "locationId");
            UUID productId = uuidOrNull(payload, "productId");
            UUID variantId = uuidOrNull(payload, "variantId");
            if (EVENT_STOCK_CHANGED.equals(evt.type())) {
                reportingService.applyStockChanged(
                        locationId,
                        productId,
                        variantId,
                        decimalOrNull(payload, "unitCost"),
                        decimalOrZero(payload, "onHand"),
                        decimalOrZero(payload, "available"));
            } else {
                reportingService.applyStockLow(
                        locationId,
                        productId,
                        variantId,
                        decimalOrNull(payload, "available"));
            }
        });
    }

    @KafkaListener(
            topics = "${reporting.kafka.topics.payment:payment.events}",
            groupId = "${spring.kafka.consumer.group-id:reporting-service}")
    public void onPaymentEvent(String rawMessage) {
        EventEnvelope<JsonNode> envelope = parseEnvelope(rawMessage);
        if (envelope == null || envelope.businessId() == null) {
            return;
        }
        if (!EVENT_PAYMENT_COMPLETED.equals(envelope.type()) && !EVENT_REFUND_COMPLETED.equals(envelope.type())) {
            return;
        }
        idempotentConsumer.consume(envelope, evt -> {
            JsonNode payload = evt.payload();
            Instant occurredAt = instantOrDefault(payload, "occurredAt", evt.occurredAt());
            String currency = textOrNull(payload, "currency");
            if (EVENT_PAYMENT_COMPLETED.equals(evt.type())) {
                reportingService.applyPaymentCompleted(
                        textOrNull(payload, "method"),
                        currency,
                        decimalOrZero(payload, "amount"),
                        occurredAt);
            } else {
                reportingService.applyPaymentRefund(
                        currency,
                        decimalOrZero(payload, "refundAmount"),
                        occurredAt);
            }
        });
    }

    private EventEnvelope<JsonNode> parseEnvelope(String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);
            String eventIdText = textOrNull(root, "eventId");
            String type = textOrNull(root, "type");
            if (eventIdText == null || type == null) {
                return null;
            }
            return new EventEnvelope<>(
                    UUID.fromString(eventIdText),
                    type,
                    root.hasNonNull("version") ? root.get("version").asInt(1) : 1,
                    instantOrDefault(root, "occurredAt", Instant.now()),
                    textOrNull(root, "businessId"),
                    textOrNull(root, "correlationId"),
                    root.get("payload"));
        } catch (Exception ex) {
            log.warn("Ignoring malformed event payload in reporting-service: {}", ex.getMessage());
            return null;
        }
    }

    private List<SaleLineInput> parseSaleLines(JsonNode arrayNode) {
        List<SaleLineInput> lines = new ArrayList<>();
        if (arrayNode == null || !arrayNode.isArray()) {
            return lines;
        }
        for (JsonNode node : arrayNode) {
            lines.add(new SaleLineInput(
                    uuidOrNull(node, "productId"),
                    decimalOrZero(node, "qty"),
                    decimalOrZero(node, "lineTotal"),
                    decimalOrZero(node, "unitCost")));
        }
        return lines;
    }

    private List<PurchaseLineInput> parsePurchaseLines(JsonNode arrayNode) {
        List<PurchaseLineInput> lines = new ArrayList<>();
        if (arrayNode == null || !arrayNode.isArray()) {
            return lines;
        }
        for (JsonNode node : arrayNode) {
            lines.add(new PurchaseLineInput(
                    uuidOrNull(node, "productId"),
                    decimalOrZero(node, "qty"),
                    decimalOrZero(node, "unitCost")));
        }
        return lines;
    }

    private UUID uuidOrNull(JsonNode node, String field) {
        String text = textOrNull(node, field);
        return text != null ? UUID.fromString(text) : null;
    }

    private BigDecimal decimalOrZero(JsonNode node, String field) {
        BigDecimal value = decimalOrNull(node, field);
        return value != null ? value : BigDecimal.ZERO;
    }

    private BigDecimal decimalOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        return node.get(field).decimalValue();
    }

    private Instant instantOrDefault(JsonNode node, String field, Instant fallback) {
        String text = textOrNull(node, field);
        if (text == null) {
            return fallback != null ? fallback : Instant.now();
        }
        return Instant.parse(text);
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String text = node.get(field).asString("");
        return text.isBlank() ? null : text;
    }
}
