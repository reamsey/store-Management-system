package com.storesaas.platform.database;

import com.storesaas.platform.common.context.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

/**
 * Multi-tenant {@link BaseEntity} enforcing {@code business_id} ownership and automatic Hibernate tenant filtering.
 */
@MappedSuperclass
@FilterDef(
        name = TenantFilterConstants.TENANT_FILTER_NAME,
        parameters = @ParamDef(name = TenantFilterConstants.BUSINESS_ID_PARAM, type = String.class),
        defaultCondition = "business_id = :businessId"
)
@Filter(name = TenantFilterConstants.TENANT_FILTER_NAME)
public abstract class TenantBaseEntity extends BaseEntity {

    @Column(name = TenantFilterConstants.BUSINESS_ID_COLUMN, nullable = false, updatable = false)
    private String businessId;

    public String getBusinessId() {
        return businessId;
    }

    public void setBusinessId(String businessId) {
        this.businessId = businessId;
    }

    @PrePersist
    protected void assignTenantBeforePersist() {
        if (this.businessId == null || this.businessId.isBlank()) {
            this.businessId = TenantContext.requireBusinessId();
        }
    }
}
