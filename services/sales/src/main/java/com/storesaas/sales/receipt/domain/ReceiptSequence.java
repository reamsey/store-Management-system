package com.storesaas.sales.receipt.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(
        name = "receipt_sequences",
        uniqueConstraints = @UniqueConstraint(name = "uq_receipt_seq_business_branch", columnNames = {"business_id", "branch_id"})
)
public class ReceiptSequence extends TenantBaseEntity {

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "last_sequence", nullable = false)
    private long lastSequence;

    public long nextNumber() {
        this.lastSequence += 1;
        return this.lastSequence;
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public long getLastSequence() {
        return lastSequence;
    }

    public void setLastSequence(long lastSequence) {
        this.lastSequence = lastSequence;
    }
}
