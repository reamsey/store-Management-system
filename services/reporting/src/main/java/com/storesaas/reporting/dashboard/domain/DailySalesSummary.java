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
        name = "daily_sales_summaries",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_daily_sales_key",
                columnNames = {"business_id", "report_date", "branch_id", "cashier_id", "currency"})
)
public class DailySalesSummary extends TenantBaseEntity {

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "cashier_id", nullable = false, length = 128)
    private String cashierId;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "sale_count", nullable = false)
    private int saleCount;

    @Column(name = "gross_revenue", nullable = false, precision = 19, scale = 2)
    private BigDecimal grossRevenue = BigDecimal.ZERO;

    @Column(name = "discount_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal discountTotal = BigDecimal.ZERO;

    @Column(name = "tax_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxTotal = BigDecimal.ZERO;

    @Column(name = "cogs_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal cogsTotal = BigDecimal.ZERO;

    @Column(name = "gross_profit", nullable = false, precision = 19, scale = 2)
    private BigDecimal grossProfit = BigDecimal.ZERO;

    public void addSale(BigDecimal revenue, BigDecimal discount, BigDecimal tax, BigDecimal cogs) {
        this.saleCount += 1;
        this.grossRevenue = this.grossRevenue.add(revenue);
        this.discountTotal = this.discountTotal.add(discount);
        this.taxTotal = this.taxTotal.add(tax);
        this.cogsTotal = this.cogsTotal.add(cogs);
        this.grossProfit = this.grossRevenue.subtract(this.cogsTotal);
    }

    public void subtractReturn(BigDecimal refundTotal, BigDecimal cogsReversed) {
        this.grossRevenue = this.grossRevenue.subtract(refundTotal);
        this.cogsTotal = this.cogsTotal.subtract(cogsReversed);
        this.grossProfit = this.grossRevenue.subtract(this.cogsTotal);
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

    public String getCashierId() {
        return cashierId;
    }

    public void setCashierId(String cashierId) {
        this.cashierId = cashierId;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public int getSaleCount() {
        return saleCount;
    }

    public BigDecimal getGrossRevenue() {
        return grossRevenue;
    }

    public BigDecimal getDiscountTotal() {
        return discountTotal;
    }

    public BigDecimal getTaxTotal() {
        return taxTotal;
    }

    public BigDecimal getCogsTotal() {
        return cogsTotal;
    }

    public BigDecimal getGrossProfit() {
        return grossProfit;
    }
}
