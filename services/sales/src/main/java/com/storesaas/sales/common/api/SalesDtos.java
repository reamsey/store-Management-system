package com.storesaas.sales.common.api;

import com.storesaas.sales.order.domain.SaleOrderStatus;
import com.storesaas.sales.shift.domain.ShiftStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SalesDtos {

    private SalesDtos() {
    }

    public record OpenShiftRequest(
            @NotNull UUID branchId,
            @DecimalMin("0.00") BigDecimal openingCash,
            @Size(min = 3, max = 3) String currency,
            @DecimalMin("0.00") BigDecimal openingCashUsd,
            @DecimalMin("0.00") BigDecimal openingCashKhr,
            @DecimalMin("1.00") BigDecimal exchangeRate) {

        public OpenShiftRequest(UUID branchId, BigDecimal openingCash, String currency) {
            this(branchId, openingCash, currency, null, null, null);
        }
    }

    public record CloseShiftRequest(
            @NotNull @DecimalMin("0.00") BigDecimal countedCash) {
    }

    public record ShiftDto(
            UUID id,
            String businessId,
            UUID branchId,
            String cashierUserId,
            ShiftStatus status,
            String currency,
            BigDecimal openingCash,
            BigDecimal openingCashUsd,
            BigDecimal openingCashKhr,
            BigDecimal expectedCash,
            BigDecimal countedCash,
            BigDecimal varianceAmount,
            Instant openedAt,
            Instant closedAt) {
    }

    public record SaleLineInput(
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.001") BigDecimal qty,
            @DecimalMin("0.00") BigDecimal lineDiscount,
            @DecimalMin("0.00") BigDecimal fallbackUnitPrice,
            @DecimalMin("0.00") BigDecimal fallbackUnitCost,
            String fallbackProductName) {
    }

    public record CreateSaleOrderRequest(
            @NotNull UUID branchId,
            UUID locationId,
            UUID customerId,
            @Size(min = 3, max = 3) String currency,
            @DecimalMin("0.00") BigDecimal orderDiscountAmount,
            @DecimalMin("0.00") BigDecimal taxAmount,
            @NotBlank String paymentMethod,
            @NotEmpty @Valid List<SaleLineInput> lines) {
    }

    public record SaleOrderLineDto(
            UUID id,
            UUID productId,
            UUID variantId,
            String productName,
            BigDecimal qty,
            BigDecimal unitPrice,
            BigDecimal unitCost,
            BigDecimal lineDiscount,
            BigDecimal lineTotal) {
    }

    public record SaleOrderDto(
            UUID id,
            String businessId,
            String saleNumber,
            UUID shiftId,
            UUID branchId,
            UUID locationId,
            String cashierUserId,
            UUID customerId,
            String currency,
            SaleOrderStatus status,
            BigDecimal subtotalAmount,
            BigDecimal lineDiscountTotal,
            BigDecimal orderDiscountAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String paymentMethod,
            UUID paymentId,
            String receiptNumber,
            Instant completedAt,
            List<SaleOrderLineDto> lines,
            Instant createdAt) {
    }

    public record ReceiptDto(
            UUID id,
            UUID saleOrderId,
            UUID branchId,
            String receiptNumber,
            String printablePayload,
            Instant issuedAt) {
    }

    public record ReturnLineInput(
            @NotNull UUID productId,
            UUID variantId,
            @NotNull @DecimalMin("0.001") BigDecimal qtyReturned) {
    }

    public record CreateSalesReturnRequest(
            @NotNull UUID saleOrderId,
            UUID locationId,
            @Size(max = 500) String reason,
            @NotEmpty @Valid List<ReturnLineInput> lines) {
    }

    public record SalesReturnLineDto(
            UUID id,
            UUID productId,
            UUID variantId,
            BigDecimal qtyReturned,
            BigDecimal unitPrice,
            BigDecimal unitCost,
            BigDecimal lineTotal) {
    }

    public record SalesReturnDto(
            UUID id,
            String businessId,
            String returnNumber,
            UUID saleOrderId,
            UUID branchId,
            UUID locationId,
            String reason,
            BigDecimal refundTotal,
            String currency,
            String status,
            Instant confirmedAt,
            List<SalesReturnLineDto> lines) {
    }
}
