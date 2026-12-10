package com.storesaas.reporting.dashboard.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
        name = "daily_payment_summaries",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_daily_payment_key",
                columnNames = {"business_id", "report_date", "payment_method", "currency"})
)
public class DailyPaymentSummary extends TenantBaseEntity {

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "payment_method", nullable = false, length = 32)
    private String paymentMethod;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "collected_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal collectedTotal = BigDecimal.ZERO;

    @Column(name = "refunded_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal refundedTotal = BigDecimal.ZERO;

    @Column(name = "net_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal netTotal = BigDecimal.ZERO;

    public void addCollection(BigDecimal amount) {
        this.collectedTotal = this.collectedTotal.add(amount);
        this.netTotal = this.collectedTotal.subtract(this.refundedTotal);
    }

    public void addRefund(BigDecimal amount) {
        this.refundedTotal = this.refundedTotal.add(amount);
        this.netTotal = this.collectedTotal.subtract(this.refundedTotal);
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getCollectedTotal() {
        return collectedTotal;
    }

    public BigDecimal getRefundedTotal() {
        return refundedTotal;
    }

    public BigDecimal getNetTotal() {
        return netTotal;
    }
}
