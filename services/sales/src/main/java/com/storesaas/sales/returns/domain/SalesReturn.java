package com.storesaas.sales.returns.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
        name = "sales_returns",
        uniqueConstraints = @UniqueConstraint(name = "uq_sales_returns_business_number", columnNames = {"business_id", "return_number"})
)
public class SalesReturn extends TenantBaseEntity {

    @Column(name = "return_number", nullable = false, length = 64)
    private String returnNumber;

    @Column(name = "sale_order_id", nullable = false)
    private UUID saleOrderId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "location_id")
    private UUID locationId;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "refund_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal refundTotal = BigDecimal.ZERO;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "status", nullable = false, length = 32)
    private String status = "CONFIRMED";

    @Column(name = "confirmed_at", nullable = false)
    private Instant confirmedAt;

    @OneToMany(mappedBy = "salesReturn", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<SalesReturnLine> lines = new ArrayList<>();

    public void addLine(SalesReturnLine line) {
        line.setSalesReturn(this);
        this.lines.add(line);
    }

    public String getReturnNumber() {
        return returnNumber;
    }

    public void setReturnNumber(String returnNumber) {
        this.returnNumber = returnNumber;
    }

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

    public BigDecimal getRefundTotal() {
        return refundTotal;
    }

    public void setRefundTotal(BigDecimal refundTotal) {
        this.refundTotal = refundTotal;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(Instant confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public List<SalesReturnLine> getLines() {
        return lines;
    }
}
