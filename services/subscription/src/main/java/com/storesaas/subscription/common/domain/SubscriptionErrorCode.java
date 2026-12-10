package com.storesaas.subscription.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Stable domain error codes for Subscription Service.
 */
public enum SubscriptionErrorCode implements ErrorCode {

    PLAN_NOT_FOUND("SUBSCRIPTION_PLAN_NOT_FOUND", HttpStatus.NOT_FOUND, "SaaS plan not found"),
    PLAN_CODE_EXISTS("SUBSCRIPTION_PLAN_CODE_EXISTS", HttpStatus.CONFLICT, "SaaS plan code already exists"),
    PLAN_INACTIVE("SUBSCRIPTION_PLAN_INACTIVE", HttpStatus.CONFLICT, "SaaS plan is not active"),
    SUBSCRIPTION_NOT_FOUND("SUBSCRIPTION_NOT_FOUND", HttpStatus.NOT_FOUND, "Subscription not found for tenant"),
    INVALID_BILLING_CYCLE("SUBSCRIPTION_INVALID_BILLING_CYCLE", HttpStatus.BAD_REQUEST, "Unsupported billing cycle");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    SubscriptionErrorCode(String code, HttpStatus status, String defaultMessage) {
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
