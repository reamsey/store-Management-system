package com.storesaas.productservice.product.domain;

import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Product catalog aggregate referencing external Reference Data IDs and Media IDs.
 */
@Entity
@Table(name = "products")
public class Product extends TenantBaseEntity {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "brand_id")
    private UUID brandId;

    @Column(name = "unit_id")
    private UUID unitId;

    @Column(name = "product_type_id")
    private UUID productTypeId;

    @Column(name = "primary_image_media_id")
    private UUID primaryImageMediaId;

    @ElementCollection
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "media_id", nullable = false)
    private List<UUID> imageMediaIds = new ArrayList<>();

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public void setBrandId(UUID brandId) {
        this.brandId = brandId;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public void setUnitId(UUID unitId) {
        this.unitId = unitId;
    }

    public UUID getProductTypeId() {
        return productTypeId;
    }

    public void setProductTypeId(UUID productTypeId) {
        this.productTypeId = productTypeId;
    }

    public UUID getPrimaryImageMediaId() {
        return primaryImageMediaId;
    }

    public void setPrimaryImageMediaId(UUID primaryImageMediaId) {
        this.primaryImageMediaId = primaryImageMediaId;
    }

    public List<UUID> getImageMediaIds() {
        return imageMediaIds;
    }

    public void setImageMediaIds(List<UUID> imageMediaIds) {
        this.imageMediaIds = imageMediaIds == null ? new ArrayList<>() : new ArrayList<>(imageMediaIds);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
