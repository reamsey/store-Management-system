package com.storesaas.payment.events.infrastructure;

import com.storesaas.payment.payment.domain.PaymentDirection;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PaymentEventPayloads {

    private PaymentEventPayloads() {
    }

    public record PaymentEventPayload(
            UUID paymentId,
            String paymentNumber,
            PaymentMethod method,
            PaymentStatus status,
            PaymentDirection direction,
            String referenceType,
            UUID referenceId,
            BigDecimal amount,
            String currency,
            String externalReference,
            String failureReason,
            Instant occurredAt) {
    }

    public record RefundEventPayload(
            UUID refundId,
            UUID paymentId,
            UUID referenceId,
            String referenceType,
            BigDecimal refundAmount,
            BigDecimal totalRefundedAmount,
            String currency,
            String reason,
            Instant occurredAt) {
    }
}
