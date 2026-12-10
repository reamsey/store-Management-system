package com.storesaas.platform.exception;

import org.springframework.http.HttpStatus;

/**
 * Standard platform error codes shared across all microservices.
 */
public enum CommonErrorCode implements ErrorCode {

    BAD_REQUEST("COMMON_BAD_REQUEST", HttpStatus.BAD_REQUEST, "Invalid request"),
    VALIDATION_ERROR("COMMON_VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Validation failed"),
    UNAUTHORIZED("COMMON_UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "Authentication is required"),
    FORBIDDEN("COMMON_FORBIDDEN", HttpStatus.FORBIDDEN, "Access denied"),
    RESOURCE_NOT_FOUND("COMMON_RESOURCE_NOT_FOUND", HttpStatus.NOT_FOUND, "Requested resource was not found"),
    CONFLICT("COMMON_CONFLICT", HttpStatus.CONFLICT, "Resource conflict"),
    TENANT_CONTEXT_MISSING("COMMON_TENANT_CONTEXT_MISSING", HttpStatus.FORBIDDEN, "Missing business_id tenant context"),
    IDEMPOTENCY_CONFLICT("COMMON_IDEMPOTENCY_CONFLICT", HttpStatus.CONFLICT, "Duplicate idempotency key"),
    DOWNSTREAM_SERVICE_ERROR("COMMON_DOWNSTREAM_ERROR", HttpStatus.BAD_GATEWAY, "Downstream service call failed"),
    INTERNAL_ERROR("COMMON_INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    CommonErrorCode(String code, HttpStatus status, String defaultMessage) {
        this.code = code;
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }
}
