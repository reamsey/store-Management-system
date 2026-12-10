package com.storesaas.purchase.order.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.purchase.common.domain.PurchaseErrorCode;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "purchase_orders",
        uniqueConstraints = @UniqueConstraint(name = "uq_purchase_orders_business_number", columnNames = {"business_id", "order_number"})
)
public class PurchaseOrder extends TenantBaseEntity {

    @Column(name = "order_number", nullable = false, length = 64)
    private String orderNumber;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    public void approve() {
        if (this.status != PurchaseOrderStatus.DRAFT) {
            throw new BusinessException(
                    PurchaseErrorCode.INVALID_STATE_TRANSITION,
                    "Cannot approve purchase order from status " + this.status);
        }
        this.status = PurchaseOrderStatus.APPROVED;
        this.approvedAt = Instant.now();
    }

    public void cancel() {
        if (this.status != PurchaseOrderStatus.DRAFT && this.status != PurchaseOrderStatus.APPROVED) {
            throw new BusinessException(
                    PurchaseErrorCode.INVALID_STATE_TRANSITION,
                    "Cannot cancel purchase order from status " + this.status);
        }
        this.status = PurchaseOrderStatus.CANCELLED;
    }

    public void recordReceivedLine(UUID productId, UUID variantId, BigDecimal qty) {
        if (this.status != PurchaseOrderStatus.APPROVED && this.status != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new BusinessException(
                    PurchaseErrorCode.INVALID_STATE_TRANSITION,
                    "Cannot receive goods for purchase order in status " + this.status);
        }
        PurchaseOrderLine line = this.lines.stream()
                .filter(l -> Objects.equals(l.getProductId(), productId) && Objects.equals(l.getVariantId(), variantId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        PurchaseErrorCode.INVALID_LINE_ITEM,
                        "Product " + productId + " is not on purchase order " + orderNumber));
        line.receive(qty);
    }

    public void refreshReceivingStatus() {
        boolean allReceived = !this.lines.isEmpty() && this.lines.stream().allMatch(PurchaseOrderLine::isFullyReceived);
        this.status = allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED;
    }

    public void addLine(PurchaseOrderLine line) {
        line.setPurchaseOrder(this);
        this.lines.add(line);
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public UUID getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(UUID supplierId) {
        this.supplierId = supplierId;
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public PurchaseOrderStatus getStatus() {
        return status;
    }

    public void setStatus(PurchaseOrderStatus status) {
        this.status = status;
    }

    public LocalDate getExpectedDate() {
        return expectedDate;
    }

    public void setExpectedDate(LocalDate expectedDate) {
        this.expectedDate = expectedDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }

    public List<PurchaseOrderLine> getLines() {
        return lines;
    }
}
