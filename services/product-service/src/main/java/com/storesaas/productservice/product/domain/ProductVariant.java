package com.storesaas.productservice.product.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Sellable product variant / SKU scoped by {@code business_id}.
 */
@Entity
@Table(name = "product_variants")
public class ProductVariant extends TenantBaseEntity {

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "sku", nullable = false, length = 100)
    private String sku;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "option_values", length = 500)
    private String optionValues;

    @Column(name = "image_media_id")
    private UUID imageMediaId;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOptionValues() {
        return optionValues;
    }

    public void setOptionValues(String optionValues) {
        this.optionValues = optionValues;
    }

    public UUID getImageMediaId() {
        return imageMediaId;
    }

    public void setImageMediaId(UUID imageMediaId) {
        this.imageMediaId = imageMediaId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
