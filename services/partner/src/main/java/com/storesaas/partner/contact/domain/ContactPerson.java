package com.storesaas.partner.contact.domain;

import com.storesaas.partner.common.domain.PartnerType;
import com.storesaas.platform.database.TenantBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "contact_persons")
public class ContactPerson extends TenantBaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "partner_type", nullable = false, length = 32)
    private PartnerType partnerType;

    @Column(name = "partner_id", nullable = false)
    private UUID partnerId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "role_title", length = 100)
    private String roleTitle;

    @Column(name = "phone", length = 32)
    private String phone;

    @Column(name = "email", length = 200)
    private String email;

    @Column(name = "primary_contact", nullable = false)
    private boolean primaryContact;

    public PartnerType getPartnerType() {
        return partnerType;
    }

    public void setPartnerType(PartnerType partnerType) {
        this.partnerType = partnerType;
    }

    public UUID getPartnerId() {
        return partnerId;
    }

    public void setPartnerId(UUID partnerId) {
        this.partnerId = partnerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isPrimaryContact() {
        return primaryContact;
    }

    public void setPrimaryContact(boolean primaryContact) {
        this.primaryContact = primaryContact;
    }
}
