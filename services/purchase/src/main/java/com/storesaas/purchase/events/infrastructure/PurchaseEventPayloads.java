package com.storesaas.purchase.events.infrastructure;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PurchaseEventPayloads {

    private PurchaseEventPayloads() {
    }

    public record StockLinePayload(
            UUID productId,
            UUID variantId,
            BigDecimal qty,
            BigDecimal unitCost) {
    }

    public record GoodsReceivedPayload(
            UUID receiptId,
            String receiptNumber,
            UUID purchaseOrderId,
            UUID branchId,
            UUID locationId,
            List<StockLinePayload> lines,
            Instant occurredAt) {
    }

    public record PurchaseReturnCreatedPayload(
            UUID returnId,
            String returnNumber,
            UUID purchaseOrderId,
            UUID supplierId,
            UUID branchId,
            UUID locationId,
            List<StockLinePayload> lines,
            Instant occurredAt) {
    }
}
