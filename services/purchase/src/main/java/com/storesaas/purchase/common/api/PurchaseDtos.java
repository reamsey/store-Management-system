package com.storesaas.purchase.common.api;

import com.storesaas.purchase.order.domain.PurchaseOrderStatus;
import com.storesaas.purchase.receipt.domain.PurchaseDocumentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PurchaseDtos {

    private PurchaseDtos() {
    }

    public record OrderLineInput(
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.001") BigDecimal qtyOrdered,
            @NotNull @DecimalMin("0.00") BigDecimal unitCost) {
    }

    public record CreatePurchaseOrderRequest(
            @NotNull UUID supplierId,
            @NotNull UUID branchId,
            @Size(min = 3, max = 3) String currency,
            LocalDate expectedDate,
            @Size(max = 500) String notes,
            @NotEmpty @Valid List<OrderLineInput> lines) {
    }

    public record PurchaseOrderLineDto(
            UUID id,
            UUID productId,
            UUID variantId,
            BigDecimal qtyOrdered,
            BigDecimal qtyReceived,
            BigDecimal unitCost,
            BigDecimal lineTotal) {
    }

    public record PurchaseOrderDto(
            UUID id,
            String businessId,
            String orderNumber,
            UUID supplierId,
            UUID branchId,
            String currency,
            PurchaseOrderStatus status,
            LocalDate expectedDate,
            BigDecimal totalAmount,
            String notes,
            Instant approvedAt,
            List<PurchaseOrderLineDto> lines,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record ReceiptLineInput(
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.001") BigDecimal qtyReceived,
            @NotNull @DecimalMin("0.00") BigDecimal unitCost) {
    }

    public record CreateGoodsReceiptRequest(
            @NotNull UUID purchaseOrderId,
            @NotNull UUID branchId,
            @NotNull UUID locationId,
            @Size(max = 500) String notes,
            Boolean confirmImmediately,
            @NotEmpty @Valid List<ReceiptLineInput> lines) {
    }

    public record GoodsReceiptLineDto(
            UUID id,
            UUID productId,
            UUID variantId,
            BigDecimal qtyReceived,
            BigDecimal unitCost) {
    }

    public record GoodsReceiptDto(
            UUID id,
            String businessId,
            String receiptNumber,
            UUID purchaseOrderId,
            UUID branchId,
            UUID locationId,
            PurchaseDocumentStatus status,
            String notes,
            Instant confirmedAt,
            List<GoodsReceiptLineDto> lines,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record ReturnLineInput(
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.001") BigDecimal qtyReturned,
            @NotNull @DecimalMin("0.00") BigDecimal unitCost) {
    }

    public record CreatePurchaseReturnRequest(
            UUID purchaseOrderId,
            @NotNull UUID supplierId,
            @NotNull UUID branchId,
            @NotNull UUID locationId,
            @Size(max = 500) String reason,
            Boolean confirmImmediately,
            @NotEmpty @Valid List<ReturnLineInput> lines) {
    }

    public record PurchaseReturnLineDto(
            UUID id,
            UUID productId,
            UUID variantId,
            BigDecimal qtyReturned,
            BigDecimal unitCost) {
    }

    public record PurchaseReturnDto(
            UUID id,
            String businessId,
            String returnNumber,
            UUID purchaseOrderId,
            UUID supplierId,
            UUID branchId,
            UUID locationId,
            String reason,
            PurchaseDocumentStatus status,
            Instant confirmedAt,
            List<PurchaseReturnLineDto> lines,
            Instant createdAt,
            Instant updatedAt) {
    }
}
