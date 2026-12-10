package com.storesaas.platform.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.storesaas.platform.common.context.CorrelationIdContext;

import java.time.Instant;

/**
 * Standard envelope for REST API responses across Store Management SaaS services.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        String message,
        Instant timestamp,
        String correlationId) {

    public static <T> ApiResponse<T> ok(T data) {
        return ok(data, null);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(
                true,
                data,
                message,
                Instant.now(),
                CorrelationIdContext.getCorrelationId().orElse(null));
    }

    public static <T> ApiResponse<T> created(T data) {
        return ok(data, "Created");
    }

    public static ApiResponse<Void> empty(String message) {
        return ok(null, message);
    }
}
