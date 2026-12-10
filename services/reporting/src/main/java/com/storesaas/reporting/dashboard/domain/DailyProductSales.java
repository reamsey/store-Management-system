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
        name = "daily_product_sales",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_daily_product_sales_key",
                columnNames = {"business_id", "report_date", "product_id"})
)
public class DailyProductSales extends TenantBaseEntity {

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "qty_sold", nullable = false, precision = 19, scale = 3)
    private BigDecimal qtySold = BigDecimal.ZERO;

    @Column(name = "revenue_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal revenueTotal = BigDecimal.ZERO;

    @Column(name = "cogs_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal cogsTotal = BigDecimal.ZERO;

    public void addLine(BigDecimal qty, BigDecimal revenue, BigDecimal cogs) {
        this.qtySold = this.qtySold.add(qty);
        this.revenueTotal = this.revenueTotal.add(revenue);
        this.cogsTotal = this.cogsTotal.add(cogs);
    }

    public void subtractLine(BigDecimal qty, BigDecimal refund, BigDecimal cogs) {
        this.qtySold = this.qtySold.subtract(qty);
        this.revenueTotal = this.revenueTotal.subtract(refund);
        this.cogsTotal = this.cogsTotal.subtract(cogs);
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public BigDecimal getQtySold() {
        return qtySold;
    }

    public BigDecimal getRevenueTotal() {
        return revenueTotal;
    }

    public BigDecimal getCogsTotal() {
        return cogsTotal;
    }
}
