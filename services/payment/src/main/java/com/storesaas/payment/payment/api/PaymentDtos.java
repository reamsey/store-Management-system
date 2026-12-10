package com.storesaas.payment.payment.api;

import com.storesaas.payment.payment.domain.PaymentDirection;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record CreatePaymentRequest(
            @Size(max = 128) String idempotencyKey,
            @NotNull PaymentMethod method,
            PaymentDirection direction,
            @NotBlank @Size(max = 32) String referenceType,
            @NotNull UUID referenceId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @Size(min = 3, max = 3) String currency,
            @Size(max = 128) String externalReference) {
    }

    public record ConfirmPaymentRequest(
            @Size(max = 128) String externalReference) {
    }

    public record FailPaymentRequest(
            @NotBlank @Size(max = 255) String reason) {
    }

    public record CreateRefundRequest(
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank @Size(max = 255) String reason) {
    }

    public record CreateSupplierPaymentRequest(
            @Size(max = 128) String idempotencyKey,
            @NotNull UUID purchaseOrderId,
            @NotNull UUID supplierId,
            @NotNull PaymentMethod method,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @Size(min = 3, max = 3) String currency,
            @Size(max = 128) String referenceNumber) {
    }

    public record PaymentDto(
            UUID id,
            String businessId,
            String idempotencyKey,
            String paymentNumber,
            PaymentMethod method,
            PaymentStatus status,
            PaymentDirection direction,
            String referenceType,
            UUID referenceId,
            BigDecimal amount,
            BigDecimal refundedAmount,
            String currency,
            String qrPayload,
            String externalReference,
            String failureReason,
            Instant completedAt,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record RefundDto(
            UUID id,
            String businessId,
            UUID paymentId,
            BigDecimal amount,
            String currency,
            String reason,
            String status,
            Instant createdAt) {
    }

    public record SupplierPaymentDto(
            UUID id,
            String businessId,
            UUID purchaseOrderId,
            UUID supplierId,
            UUID paymentId,
            BigDecimal amount,
            String currency,
            PaymentMethod method,
            String referenceNumber,
            Instant paidAt) {
    }
}
