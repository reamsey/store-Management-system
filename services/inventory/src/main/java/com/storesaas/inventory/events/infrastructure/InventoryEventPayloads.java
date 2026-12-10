package com.storesaas.inventory.events.infrastructure;

import com.storesaas.inventory.stock.domain.StockMovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class InventoryEventPayloads {

    private InventoryEventPayloads() {
    }

    public record StockChangedPayload(
            UUID balanceId,
            UUID locationId,
            UUID productId,
            UUID variantId,
            StockMovementType movementType,
            String referenceType,
            UUID referenceId,
            BigDecimal qtyChanged,
            BigDecimal unitCost,
            BigDecimal onHand,
            BigDecimal available,
            Instant occurredAt) {
    }

    public record StockLowPayload(
            UUID balanceId,
            UUID locationId,
            UUID productId,
            UUID variantId,
            BigDecimal available,
            BigDecimal reorderLevel,
            Instant occurredAt) {
    }
}
