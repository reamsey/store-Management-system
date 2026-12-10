package com.storesaas.sales.order.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.sales.common.domain.SalesErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "sale_orders",
        uniqueConstraints = @UniqueConstraint(name = "uq_sale_orders_business_number", columnNames = {"business_id", "sale_number"})
)
public class SaleOrder extends TenantBaseEntity {

    @Column(name = "sale_number", nullable = false, length = 64)
    private String saleNumber;

    @Column(name = "shift_id", nullable = false)
    private UUID shiftId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "cashier_user_id", nullable = false, length = 128)
    private String cashierUserId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private SaleOrderStatus status = SaleOrderStatus.DRAFT;

    @Column(name = "subtotal_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(name = "line_discount_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal lineDiscountTotal = BigDecimal.ZERO;

    @Column(name = "order_discount_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal orderDiscountAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "payment_method", nullable = false, length = 32)
    private String paymentMethod;

    @Column(name = "payment_id")
    private UUID paymentId;

    @Column(name = "receipt_number", length = 64)
    private String receiptNumber;

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "saleOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<SaleOrderLine> lines = new ArrayList<>();

    public void markPendingPayment(UUID paymentId) {
        if (this.status != SaleOrderStatus.DRAFT) {
            throw new BusinessException(SalesErrorCode.INVALID_ORDER_STATE);
        }
        this.paymentId = paymentId;
        this.status = SaleOrderStatus.PENDING_PAYMENT;
    }

    public void markCompleted(String issuedReceiptNumber) {
        if (this.status == SaleOrderStatus.COMPLETED) {
            return;
        }
        if (this.status != SaleOrderStatus.PENDING_PAYMENT && this.status != SaleOrderStatus.DRAFT) {
            throw new BusinessException(SalesErrorCode.INVALID_ORDER_STATE);
        }
        this.receiptNumber = issuedReceiptNumber;
        this.status = SaleOrderStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void cancel() {
        if (this.status == SaleOrderStatus.COMPLETED) {
            throw new BusinessException(SalesErrorCode.INVALID_ORDER_STATE, "Completed sales must be returned, not cancelled");
        }
        this.status = SaleOrderStatus.CANCELLED;
    }

    public void addLine(SaleOrderLine line) {
        line.setSaleOrder(this);
        this.lines.add(line);
    }

    public String getSaleNumber() {
        return saleNumber;
    }

    public void setSaleNumber(String saleNumber) {
        this.saleNumber = saleNumber;
    }

    public UUID getShiftId() {
        return shiftId;
    }

    public void setShiftId(UUID shiftId) {
        this.shiftId = shiftId;
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public UUID getLocationId() {
        return locationId;
    }

    public void setLocationId(UUID locationId) {
        this.locationId = locationId;
    }

    public String getCashierUserId() {
        return cashierUserId;
    }

    public void setCashierUserId(String cashierUserId) {
        this.cashierUserId = cashierUserId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public SaleOrderStatus getStatus() {
        return status;
    }

    public void setStatus(SaleOrderStatus status) {
        this.status = status;
    }

    public BigDecimal getSubtotalAmount() {
        return subtotalAmount;
    }

    public void setSubtotalAmount(BigDecimal subtotalAmount) {
        this.subtotalAmount = subtotalAmount;
    }

    public BigDecimal getLineDiscountTotal() {
        return lineDiscountTotal;
    }

    public void setLineDiscountTotal(BigDecimal lineDiscountTotal) {
        this.lineDiscountTotal = lineDiscountTotal;
    }

    public BigDecimal getOrderDiscountAmount() {
        return orderDiscountAmount;
    }

    public void setOrderDiscountAmount(BigDecimal orderDiscountAmount) {
        this.orderDiscountAmount = orderDiscountAmount;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(BigDecimal taxAmount) {
        this.taxAmount = taxAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(UUID paymentId) {
        this.paymentId = paymentId;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public List<SaleOrderLine> getLines() {
        return lines;
    }
}
