package com.storesaas.platform.common.context;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.slf4j.MDC;

import java.util.Optional;
import java.util.UUID;

/**
 * Thread-local / MDC holder for the current request or message correlation ID.
 */
public final class CorrelationIdContext {

    private CorrelationIdContext() {
    }

    public static Optional<String> getCorrelationId() {
        String value = MDC.get(PlatformConstants.MDC_CORRELATION_ID);
        return (value == null || value.isBlank()) ? Optional.empty() : Optional.of(value);
    }

    public static String getOrGenerateCorrelationId() {
        return getCorrelationId().orElseGet(() -> {
            String generated = UUID.randomUUID().toString();
            setCorrelationId(generated);
            return generated;
        });
    }

    public static void setCorrelationId(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            clear();
            return;
        }
        MDC.put(PlatformConstants.MDC_CORRELATION_ID, correlationId.trim());
    }

    public static void clear() {
        MDC.remove(PlatformConstants.MDC_CORRELATION_ID);
    }
}
