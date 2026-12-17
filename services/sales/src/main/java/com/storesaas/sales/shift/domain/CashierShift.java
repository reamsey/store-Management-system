package com.storesaas.sales.shift.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.sales.common.domain.SalesErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shifts")
public class CashierShift extends TenantBaseEntity {

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "cashier_user_id", nullable = false, length = 128)
    private String cashierUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ShiftStatus status = ShiftStatus.OPEN;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "opening_cash", nullable = false, precision = 19, scale = 2)
    private BigDecimal openingCash;

    @Column(name = "opening_cash_usd", nullable = false, precision = 19, scale = 2)
    private BigDecimal openingCashUsd = BigDecimal.ZERO;

    @Column(name = "opening_cash_khr", nullable = false, precision = 19, scale = 2)
    private BigDecimal openingCashKhr = BigDecimal.ZERO;

    @Column(name = "expected_cash", nullable = false, precision = 19, scale = 2)
    private BigDecimal expectedCash;

    @Column(name = "counted_cash", precision = 19, scale = 2)
    private BigDecimal countedCash;

    @Column(name = "variance_amount", precision = 19, scale = 2)
    private BigDecimal varianceAmount;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    public void addCashSale(BigDecimal cashAmount) {
        if (this.status == ShiftStatus.OPEN && cashAmount != null) {
            this.expectedCash = this.expectedCash.add(cashAmount);
        }
    }

    public void close(BigDecimal counted) {
        if (this.status != ShiftStatus.OPEN) {
            throw new BusinessException(SalesErrorCode.SHIFT_ALREADY_CLOSED);
        }
        this.countedCash = counted;
        this.varianceAmount = counted.subtract(this.expectedCash);
        this.status = ShiftStatus.CLOSED;
        this.closedAt = Instant.now();
    }

    public UUID getBranchId() {
        return branchId;
    }

    public void setBranchId(UUID branchId) {
        this.branchId = branchId;
    }

    public String getCashierUserId() {
        return cashierUserId;
    }

    public void setCashierUserId(String cashierUserId) {
        this.cashierUserId = cashierUserId;
    }

    public ShiftStatus getStatus() {
        return status;
    }

    public void setStatus(ShiftStatus status) {
        this.status = status;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getOpeningCash() {
        return openingCash;
    }

    public void setOpeningCash(BigDecimal openingCash) {
        this.openingCash = openingCash;
    }

    public BigDecimal getOpeningCashUsd() {
        return openingCashUsd;
    }

    public void setOpeningCashUsd(BigDecimal openingCashUsd) {
        this.openingCashUsd = openingCashUsd;
    }

    public BigDecimal getOpeningCashKhr() {
        return openingCashKhr;
    }

    public void setOpeningCashKhr(BigDecimal openingCashKhr) {
        this.openingCashKhr = openingCashKhr;
    }

    public BigDecimal getExpectedCash() {
        return expectedCash;
    }

    public void setExpectedCash(BigDecimal expectedCash) {
        this.expectedCash = expectedCash;
    }

    public BigDecimal getCountedCash() {
        return countedCash;
    }

    public void setCountedCash(BigDecimal countedCash) {
        this.countedCash = countedCash;
    }

    public BigDecimal getVarianceAmount() {
        return varianceAmount;
    }

    public void setVarianceAmount(BigDecimal varianceAmount) {
        this.varianceAmount = varianceAmount;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public void setOpenedAt(Instant openedAt) {
        this.openedAt = openedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }
}
