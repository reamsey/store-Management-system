package com.storesaas.platform.common.context;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.slf4j.MDC;

import java.util.Optional;

/**
 * Thread-local tenant context storing the active {@code business_id} for the current execution.
 */
public final class TenantContext {

    private static final ThreadLocal<String> CURRENT_BUSINESS_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setBusinessId(String businessId) {
        if (businessId == null || businessId.isBlank()) {
            clear();
            return;
        }
        String normalized = businessId.trim();
        CURRENT_BUSINESS_ID.set(normalized);
        MDC.put(PlatformConstants.MDC_BUSINESS_ID, normalized);
    }

    public static Optional<String> getBusinessId() {
        return Optional.ofNullable(CURRENT_BUSINESS_ID.get());
    }

    public static String requireBusinessId() {
        return getBusinessId()
                .orElseThrow(() -> new IllegalStateException("Tenant business_id is not set in TenantContext"));
    }

    public static Scope openScope(String businessId) {
        String previous = CURRENT_BUSINESS_ID.get();
        setBusinessId(businessId);
        return () -> {
            if (previous == null) {
                clear();
            } else {
                setBusinessId(previous);
            }
        };
    }

    public static void clear() {
        CURRENT_BUSINESS_ID.remove();
        MDC.remove(PlatformConstants.MDC_BUSINESS_ID);
    }

    /**
     * AutoCloseable scope that restores the prior tenant context on close.
     */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
