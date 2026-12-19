package com.storesaas.inventory.events.infrastructure;

import com.storesaas.inventory.stock.application.InventoryService;
import com.storesaas.inventory.stock.application.InventoryService.StockLineMutation;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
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
 * Idempotently consumes purchase and sales stock events to maintain real-time inventory balances and movements.
 */
@Component
public class InventoryEventListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);

    private static final String EVENT_GOODS_RECEIVED = "purchase.goods-received.v1";
    private static final String EVENT_PURCHASE_RETURN = "purchase.return-created.v1";
    private static final String EVENT_SALE_COMPLETED = "sales.sale-completed.v1";
    private static final String EVENT_SALE_RETURN = "sales.return-created.v1";

    private final ObjectMapper objectMapper;
    private final IdempotentEventConsumer idempotentConsumer;
    private final InventoryService inventoryService;

    public InventoryEventListener(
            ObjectMapper objectMapper,
            IdempotentEventConsumer idempotentConsumer,
            InventoryService inventoryService) {
        this.objectMapper = objectMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.inventoryService = inventoryService;
    }

    @KafkaListener(
            topics = "${inventory.kafka.topics.purchase:purchase.events}",
            groupId = "${spring.kafka.consumer.group-id:inventory-service}")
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
            UUID locationId = uuidOrNull(payload, "locationId");
            List<StockLineMutation> lines = parseLines(payload.get("lines"));
            if (lines.isEmpty()) {
                return;
            }
            if (EVENT_GOODS_RECEIVED.equals(evt.type())) {
                UUID refId = uuidOrDefault(payload, "receiptId", evt.eventId());
                inventoryService.recordStockIn(branchId, locationId, "GOODS_RECEIPT", refId, lines);
            } else {
                UUID refId = uuidOrDefault(payload, "returnId", evt.eventId());
                inventoryService.recordStockOut(branchId, locationId, "PURCHASE_RETURN", refId, lines);
            }
        });
    }

    @KafkaListener(
            topics = "${inventory.kafka.topics.sales:sales.events}",
            groupId = "${spring.kafka.consumer.group-id:inventory-service}")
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
            UUID locationId = uuidOrNull(payload, "locationId");
            List<StockLineMutation> lines = parseLines(payload.get("lines"));
            if (lines.isEmpty()) {
                return;
            }
            if (EVENT_SALE_COMPLETED.equals(evt.type())) {
                UUID refId = uuidOrDefault(payload, "saleId", evt.eventId());
                boolean allowNegative = payload.hasNonNull("allowNegativeStock")
                        && payload.get("allowNegativeStock").asBoolean(false);
                inventoryService.recordStockOut(branchId, locationId, "SALE", refId, lines, allowNegative);
            } else {
                UUID refId = uuidOrDefault(payload, "returnId", evt.eventId());
                inventoryService.recordStockIn(branchId, locationId, "SALES_RETURN", refId, lines);
            }
        });
    }

    private List<StockLineMutation> parseLines(JsonNode linesNode) {
        if (linesNode == null || !linesNode.isArray()) {
            return List.of();
        }
        List<StockLineMutation> lines = new ArrayList<>();
        for (JsonNode item : linesNode) {
            UUID productId = uuidOrNull(item, "productId");
            if (productId == null) {
                continue;
            }
            UUID variantId = uuidOrNull(item, "variantId");
            BigDecimal qty = item.hasNonNull("qty") ? item.get("qty").decimalValue() : BigDecimal.ZERO;
            BigDecimal unitCost = item.hasNonNull("unitCost") ? item.get("unitCost").decimalValue() : null;
            if (qty.signum() > 0) {
                lines.add(new StockLineMutation(productId, variantId, qty, unitCost));
            }
        }
        return lines;
    }

    private EventEnvelope<JsonNode> parseEnvelope(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return null;
        }
        JsonNode root = objectMapper.readTree(rawMessage);
        UUID eventId = uuidOrNull(root, "eventId");
        String type = root.hasNonNull("type") ? root.get("type").asString() : null;
        if (eventId == null || type == null || type.isBlank()) {
            log.warn("Ignoring malformed Kafka message in inventory listener");
            return null;
        }
        int version = root.hasNonNull("version") ? root.get("version").asInt(1) : 1;
        String businessId = root.hasNonNull("businessId") ? root.get("businessId").asString() : null;
        String correlationId = root.hasNonNull("correlationId") ? root.get("correlationId").asString() : null;
        String occurredAtText = root.hasNonNull("occurredAt") ? root.get("occurredAt").asString() : null;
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
    }

    private UUID uuidOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String text = node.get(field).asString("");
        return text.isBlank() ? null : UUID.fromString(text);
    }

    private UUID uuidOrDefault(JsonNode node, String field, UUID fallback) {
        UUID parsed = uuidOrNull(node, field);
        return parsed != null ? parsed : fallback;
    }
}
