package com.storesaas.sales.events.infrastructure;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SalesEventPayloads {

    private SalesEventPayloads() {
    }

    public record SaleLineEventPayload(
            UUID productId,
            UUID variantId,
            BigDecimal qty,
            BigDecimal unitPrice,
            BigDecimal unitCost,
            BigDecimal lineTotal) {
    }

    public record SaleCompletedPayload(
            UUID saleId,
            String saleNumber,
            String receiptNumber,
            UUID branchId,
            UUID locationId,
            String cashierId,
            UUID customerId,
            String paymentMethod,
            UUID paymentId,
            String currency,
            BigDecimal subtotalAmount,
            BigDecimal discountTotal,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            List<SaleLineEventPayload> lines,
            boolean allowNegativeStock,
            Instant occurredAt) {
    }

    public record SalesReturnCreatedPayload(
            UUID returnId,
            String returnNumber,
            UUID saleId,
            UUID branchId,
            UUID locationId,
            String currency,
            BigDecimal refundTotal,
            List<SaleLineEventPayload> lines,
            Instant occurredAt) {
    }
}
