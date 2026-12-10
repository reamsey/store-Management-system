package com.storesaas.platform.database;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;

/**
 * Automatically applies Hibernate's {@code tenantFilter} before Spring Data JPA repository invocations.
 */
@Aspect
public class TenantFilterAspect {

    private final TenantFilterSupport tenantFilterSupport;

    public TenantFilterAspect(TenantFilterSupport tenantFilterSupport) {
        this.tenantFilterSupport = tenantFilterSupport;
    }

    @Before("target(org.springframework.data.repository.Repository)")
    public void applyTenantFilter() {
        tenantFilterSupport.enableForCurrentTenant();
    }
}
