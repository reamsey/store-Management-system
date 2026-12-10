package com.storesaas.business.settings.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Per-business operational defaults (receipt footer, tax rate, low-stock threshold, stock policy).
 */
@Entity
@Table(name = "business_settings")
public class BusinessSettings extends TenantBaseEntity {

    @Column(name = "receipt_footer", length = 500)
    private String receiptFooter;

    @Column(name = "tax_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "low_stock_default_threshold", nullable = false)
    private int lowStockDefaultThreshold = 10;

    @Column(name = "allow_negative_stock", nullable = false)
    private boolean allowNegativeStock;

    public String getReceiptFooter() {
        return receiptFooter;
    }

    public void setReceiptFooter(String receiptFooter) {
        this.receiptFooter = receiptFooter;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public void setTaxRate(BigDecimal taxRate) {
        this.taxRate = taxRate;
    }

    public int getLowStockDefaultThreshold() {
        return lowStockDefaultThreshold;
    }

    public void setLowStockDefaultThreshold(int lowStockDefaultThreshold) {
        this.lowStockDefaultThreshold = lowStockDefaultThreshold;
    }

    public boolean isAllowNegativeStock() {
        return allowNegativeStock;
    }

    public void setAllowNegativeStock(boolean allowNegativeStock) {
        this.allowNegativeStock = allowNegativeStock;
    }
}
