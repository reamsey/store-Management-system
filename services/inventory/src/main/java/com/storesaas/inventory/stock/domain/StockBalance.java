package com.storesaas.inventory.stock.domain;

import com.storesaas.inventory.common.domain.InventoryErrorCode;
import com.storesaas.platform.database.TenantBaseEntity;
import com.storesaas.platform.exception.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Entity
@Table(name = "stock_balances")
public class StockBalance extends TenantBaseEntity {

    @Column(name = "location_id", nullable = false)
    private UUID locationId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "variant_id")
    private UUID variantId;

    @Column(name = "on_hand", nullable = false, precision = 19, scale = 3)
    private BigDecimal onHand = BigDecimal.ZERO;

    @Column(name = "reserved", nullable = false, precision = 19, scale = 3)
    private BigDecimal reserved = BigDecimal.ZERO;

    @Column(name = "available", nullable = false, precision = 19, scale = 3)
    private BigDecimal available = BigDecimal.ZERO;

    @Column(name = "reorder_level", nullable = false, precision = 19, scale = 3)
    private BigDecimal reorderLevel = new BigDecimal("5.000");

    @Column(name = "average_unit_cost", nullable = false, precision = 19, scale = 2)
    private BigDecimal averageUnitCost = BigDecimal.ZERO;

    public void increase(BigDecimal qty, BigDecimal incomingCost) {
        if (qty == null || qty.signum() <= 0) {
            throw new IllegalArgumentException("qty must be positive");
        }
        BigDecimal totalOld = this.onHand.max(BigDecimal.ZERO).multiply(this.averageUnitCost);
        BigDecimal unitCost = incomingCost != null ? incomingCost : this.averageUnitCost;
        BigDecimal newOnHand = this.onHand.add(qty);
        if (newOnHand.signum() > 0) {
            this.averageUnitCost = totalOld.add(qty.multiply(unitCost))
                    .divide(newOnHand, 2, RoundingMode.HALF_UP);
        }
        this.onHand = newOnHand;
        recomputeAvailable();
    }

    public void decrease(BigDecimal qty) {
        decrease(qty, false);
    }

    public void decrease(BigDecimal qty, boolean allowNegative) {
        if (qty == null || qty.signum() <= 0) {
            throw new IllegalArgumentException("qty must be positive");
        }
        if (!allowNegative && this.available.compareTo(qty) < 0) {
            throw new BusinessException(
                    InventoryErrorCode.INSUFFICIENT_STOCK,
                    "Insufficient stock for product " + productId + ": available=" + available + ", requested=" + qty);
        }
        this.onHand = this.onHand.subtract(qty);
        recomputeAvailable();
    }

    public void adjustBy(BigDecimal deltaQty) {
        BigDecimal nextAvailable = this.available.add(deltaQty);
        if (nextAvailable.signum() < 0) {
            throw new BusinessException(
                    InventoryErrorCode.INSUFFICIENT_STOCK,
                    "Adjustment would make available stock negative: available=" + available + ", delta=" + deltaQty);
        }
        this.onHand = this.onHand.add(deltaQty);
        recomputeAvailable();
    }

    public boolean isLowStock() {
        return this.reorderLevel != null
                && this.reorderLevel.signum() > 0
                && this.available.compareTo(this.reorderLevel) <= 0;
    }

    private void recomputeAvailable() {
        this.available = this.onHand.subtract(this.reserved);
    }

    public UUID getLocationId() {
        return locationId;
    }

    public void setLocationId(UUID locationId) {
        this.locationId = locationId;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public UUID getVariantId() {
        return variantId;
    }

    public void setVariantId(UUID variantId) {
        this.variantId = variantId;
    }

    public BigDecimal getOnHand() {
        return onHand;
    }

    public void setOnHand(BigDecimal onHand) {
        this.onHand = onHand;
        recomputeAvailable();
    }

    public BigDecimal getReserved() {
        return reserved;
    }

    public void setReserved(BigDecimal reserved) {
        this.reserved = reserved;
        recomputeAvailable();
    }

    public BigDecimal getAvailable() {
        return available;
    }

    public BigDecimal getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(BigDecimal reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public BigDecimal getAverageUnitCost() {
        return averageUnitCost;
    }

    public void setAverageUnitCost(BigDecimal averageUnitCost) {
        this.averageUnitCost = averageUnitCost;
    }
}
