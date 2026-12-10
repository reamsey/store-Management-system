package com.storesaas.purchase.returns.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.purchase.common.domain.PurchaseErrorCode;
import com.storesaas.purchase.receipt.domain.PurchaseDocumentStatus;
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
        name = "purchase_returns",
        uniqueConstraints = @UniqueConstraint(name = "uq_purchase_returns_business_number", columnNames = {"business_id", "return_number"})
)
public class PurchaseReturn extends TenantBaseEntity {

    @Column(name = "return_number", nullable = false, length = 64)
    private String returnNumber;

    @Column(name = "purchase_order_id")
    private UUID purchaseOrderId;

    @Column(name = "supplier_id", nullable = false)
    private UUID supplierId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "location_id", nullable = false)
    private UUID locationId;

    @Column(name = "reason", length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private PurchaseDocumentStatus status = PurchaseDocumentStatus.DRAFT;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @OneToMany(mappedBy = "purchaseReturn", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PurchaseReturnLine> lines = new ArrayList<>();

    public void confirm() {
        if (this.status != PurchaseDocumentStatus.DRAFT) {
            throw new BusinessException(
                    PurchaseErrorCode.INVALID_STATE_TRANSITION,
                    "Purchase return is already " + this.status);
        }
        this.status = PurchaseDocumentStatus.CONFIRMED;
        this.confirmedAt = Instant.now();
    }

    public void addLine(PurchaseReturnLine line) {
        line.setPurchaseReturn(this);
        this.lines.add(line);
    }

    public String getReturnNumber() {
        return returnNumber;
    }

    public void setReturnNumber(String returnNumber) {
        this.returnNumber = returnNumber;
    }

    public UUID getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public void setPurchaseOrderId(UUID purchaseOrderId) {
        this.purchaseOrderId = purchaseOrderId;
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

    public UUID getLocationId() {
        return locationId;
    }

    public void setLocationId(UUID locationId) {
        this.locationId = locationId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public PurchaseDocumentStatus getStatus() {
        return status;
    }

    public void setStatus(PurchaseDocumentStatus status) {
        this.status = status;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(Instant confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public List<PurchaseReturnLine> getLines() {
        return lines;
    }
}
