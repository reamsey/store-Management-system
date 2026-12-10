package com.storesaas.reporting.dashboard.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "daily_purchase_summaries",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_daily_purchase_key",
                columnNames = {"business_id", "report_date", "branch_id"})
)
public class DailyPurchaseSummary extends TenantBaseEntity {

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "receipt_count", nullable = false)
    private int receiptCount;

    @Column(name = "total_cost", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalCost = BigDecimal.ZERO;

    public void addReceipt(BigDecimal cost) {
        this.receiptCount += 1;
        this.totalCost = this.totalCost.add(cost);
    }

    public void subtractReturn(BigDecimal cost) {
        this.totalCost = this.totalCost.subtract(cost);
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public int getReceiptCount() {
        return receiptCount;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }
}
