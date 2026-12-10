package com.storesaas.business.business.domain;

import com.storesaas.platform.database.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Merchant tenant root entity owning a unique {@code business_id} claim value.
 */
@Entity
@Table(name = "businesses")
public class Business extends BaseEntity {

    @Column(name = "business_id", nullable = false, updatable = false, length = 64, unique = true)
    private String businessId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "logo_media_id")
    private UUID logoMediaId;

    @Column(name = "tax_id", length = 64)
    private String taxId;

    @Column(name = "default_currency", nullable = false, length = 3)
    private String defaultCurrency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private BusinessStatus status = BusinessStatus.TRIAL;

    @Column(name = "owner_user_id", length = 128)
    private String ownerUserId;

    @Column(name = "owner_name", nullable = false, length = 150)
    private String ownerName;

    @Column(name = "owner_email", nullable = false, length = 200)
    private String ownerEmail;

    @Column(name = "phone", length = 32)
    private String phone;

    public String getBusinessId() {
        return businessId;
    }

    public void setBusinessId(String businessId) {
        this.businessId = businessId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public UUID getLogoMediaId() {
        return logoMediaId;
    }

    public void setLogoMediaId(UUID logoMediaId) {
        this.logoMediaId = logoMediaId;
    }

    public String getTaxId() {
        return taxId;
    }

    public void setTaxId(String taxId) {
        this.taxId = taxId;
    }

    public String getDefaultCurrency() {
        return defaultCurrency;
    }

    public void setDefaultCurrency(String defaultCurrency) {
        this.defaultCurrency = defaultCurrency;
    }

    public BusinessStatus getStatus() {
        return status;
    }

    public void setStatus(BusinessStatus status) {
        this.status = status;
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(String ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public void setOwnerEmail(String ownerEmail) {
        this.ownerEmail = ownerEmail;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
