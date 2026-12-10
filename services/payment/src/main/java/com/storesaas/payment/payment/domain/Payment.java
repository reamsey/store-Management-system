package com.storesaas.payment.payment.domain;

import com.storesaas.payment.common.domain.PaymentErrorCode;
import com.storesaas.platform.database.TenantBaseEntity;
import com.storesaas.platform.exception.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_payments_business_idempotency", columnNames = {"business_id", "idempotency_key"}),
                @UniqueConstraint(name = "uq_payments_business_number", columnNames = {"business_id", "payment_number"})
        }
)
public class Payment extends TenantBaseEntity {

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "payment_number", nullable = false, length = 64)
    private String paymentNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 32)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 16)
    private PaymentDirection direction;

    @Column(name = "reference_type", nullable = false, length = 32)
    private String referenceType;

    @Column(name = "reference_id", nullable = false)
    private UUID referenceId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "refunded_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "qr_payload", length = 512)
    private String qrPayload;

    @Column(name = "external_reference", length = 128)
    private String externalReference;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "completed_at")
    private Instant completedAt;

    public void markCompleted(String reference) {
        if (this.status != PaymentStatus.PENDING) {
            throw new BusinessException(
                    PaymentErrorCode.INVALID_PAYMENT_STATE,
                    "Only PENDING payments can be completed (current=" + this.status + ")");
        }
        if (reference != null && !reference.isBlank()) {
            this.externalReference = reference.trim();
        }
        this.status = PaymentStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void markFailed(String reason) {
        if (this.status != PaymentStatus.PENDING) {
            throw new BusinessException(
                    PaymentErrorCode.INVALID_PAYMENT_STATE,
                    "Only PENDING payments can fail (current=" + this.status + ")");
        }
        this.status = PaymentStatus.FAILED;
        this.failureReason = reason;
    }

    public void applyRefund(BigDecimal refundAmount) {
        if (this.status != PaymentStatus.COMPLETED && this.status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new BusinessException(
                    PaymentErrorCode.INVALID_PAYMENT_STATE,
                    "Only COMPLETED or PARTIALLY_REFUNDED payments can be refunded");
        }
        BigDecimal nextRefunded = this.refundedAmount.add(refundAmount);
        if (nextRefunded.compareTo(this.amount) > 0) {
            throw new BusinessException(PaymentErrorCode.REFUND_EXCEEDS_AMOUNT);
        }
        this.refundedAmount = nextRefunded;
        this.status = nextRefunded.compareTo(this.amount) == 0
                ? PaymentStatus.REFUNDED
                : PaymentStatus.PARTIALLY_REFUNDED;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getPaymentNumber() {
        return paymentNumber;
    }

    public void setPaymentNumber(String paymentNumber) {
        this.paymentNumber = paymentNumber;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentStatus status) {
        this.status = status;
    }

    public PaymentDirection getDirection() {
        return direction;
    }

    public void setDirection(PaymentDirection direction) {
        this.direction = direction;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public void setReferenceType(String referenceType) {
        this.referenceType = referenceType;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(UUID referenceId) {
        this.referenceId = referenceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getRefundedAmount() {
        return refundedAmount;
    }

    public void setRefundedAmount(BigDecimal refundedAmount) {
        this.refundedAmount = refundedAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getQrPayload() {
        return qrPayload;
    }

    public void setQrPayload(String qrPayload) {
        this.qrPayload = qrPayload;
    }

    public String getExternalReference() {
        return externalReference;
    }

    public void setExternalReference(String externalReference) {
        this.externalReference = externalReference;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
