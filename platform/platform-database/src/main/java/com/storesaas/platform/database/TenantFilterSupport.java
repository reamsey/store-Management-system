package com.storesaas.platform.database;

import com.storesaas.platform.common.context.TenantContext;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;

import java.util.function.Supplier;

/**
 * Programmatic helper to enable or bypass Hibernate's {@code tenantFilter} on the active {@link EntityManager}.
 */
public class TenantFilterSupport {

    private final EntityManager entityManager;

    public TenantFilterSupport(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void enableForCurrentTenant() {
        Session session = entityManager.unwrap(Session.class);
        TenantContext.getBusinessId().ifPresentOrElse(
                businessId -> session.enableFilter(TenantFilterConstants.TENANT_FILTER_NAME)
                        .setParameter(TenantFilterConstants.BUSINESS_ID_PARAM, businessId),
                () -> session.disableFilter(TenantFilterConstants.TENANT_FILTER_NAME));
    }

    public void disable() {
        Session session = entityManager.unwrap(Session.class);
        session.disableFilter(TenantFilterConstants.TENANT_FILTER_NAME);
    }

    public <T> T withoutTenantFilter(Supplier<T> action) {
        Session session = entityManager.unwrap(Session.class);
        boolean wasEnabled = session.getEnabledFilter(TenantFilterConstants.TENANT_FILTER_NAME) != null;
        session.disableFilter(TenantFilterConstants.TENANT_FILTER_NAME);
        try {
            return action.get();
        } finally {
            if (wasEnabled) {
                enableForCurrentTenant();
            }
        }
    }
}
