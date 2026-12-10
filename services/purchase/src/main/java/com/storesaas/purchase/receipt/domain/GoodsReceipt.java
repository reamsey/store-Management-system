package com.storesaas.purchase.receipt.domain;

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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "goods_receipts",
        uniqueConstraints = @UniqueConstraint(name = "uq_goods_receipts_business_number", columnNames = {"business_id", "receipt_number"})
)
public class GoodsReceipt extends TenantBaseEntity {

    @Column(name = "receipt_number", nullable = false, length = 64)
    private String receiptNumber;

    @Column(name = "purchase_order_id", nullable = false)
    private UUID purchaseOrderId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "location_id", nullable = false)
    private UUID locationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private PurchaseDocumentStatus status = PurchaseDocumentStatus.DRAFT;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @OneToMany(mappedBy = "goodsReceipt", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<GoodsReceiptLine> lines = new ArrayList<>();

    public void confirm() {
        if (this.status != PurchaseDocumentStatus.DRAFT) {
            throw new BusinessException(
                    PurchaseErrorCode.INVALID_STATE_TRANSITION,
                    "Goods receipt is already " + this.status);
        }
        this.status = PurchaseDocumentStatus.CONFIRMED;
        this.confirmedAt = Instant.now();
    }

    public void addLine(GoodsReceiptLine line) {
        line.setGoodsReceipt(this);
        this.lines.add(line);
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public UUID getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public void setPurchaseOrderId(UUID purchaseOrderId) {
        this.purchaseOrderId = purchaseOrderId;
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

    public PurchaseDocumentStatus getStatus() {
        return status;
    }

    public void setStatus(PurchaseDocumentStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(Instant confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public List<GoodsReceiptLine> getLines() {
        return lines;
    }
}
