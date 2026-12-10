package com.storesaas.productservice.product.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Scannable barcode unique within a business, linked to a {@link ProductVariant}.
 */
@Entity
@Table(name = "barcodes")
public class Barcode extends TenantBaseEntity {

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Column(name = "code", nullable = false, length = 100)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 32)
    private BarcodeFormat format;

    @Column(name = "primary_barcode", nullable = false)
    private boolean primaryBarcode;

    public UUID getVariantId() {
        return variantId;
    }

    public void setVariantId(UUID variantId) {
        this.variantId = variantId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public BarcodeFormat getFormat() {
        return format;
    }

    public void setFormat(BarcodeFormat format) {
        this.format = format;
    }

    public boolean isPrimaryBarcode() {
        return primaryBarcode;
    }

    public void setPrimaryBarcode(boolean primaryBarcode) {
        this.primaryBarcode = primaryBarcode;
    }
}
