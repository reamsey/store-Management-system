package com.storesaas.sales.receipt.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "receipts",
        uniqueConstraints = @UniqueConstraint(name = "uq_receipts_business_number", columnNames = {"business_id", "receipt_number"})
)
public class Receipt extends TenantBaseEntity {

    @Column(name = "sale_order_id", nullable = false, unique = true)
    private UUID saleOrderId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "receipt_number", nullable = false, length = 64)
    private String receiptNumber;

    @Column(name = "printable_payload", nullable = false, columnDefinition = "TEXT")
    private String printablePayload;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    public UUID getSaleOrderId() {
        return saleOrderId;
    }

    public void setSaleOrderId(UUID saleOrderId) {
        this.saleOrderId = saleOrderId;
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public String getPrintablePayload() {
        return printablePayload;
    }

    public void setPrintablePayload(String printablePayload) {
        this.printablePayload = printablePayload;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(Instant issuedAt) {
        this.issuedAt = issuedAt;
    }
}
