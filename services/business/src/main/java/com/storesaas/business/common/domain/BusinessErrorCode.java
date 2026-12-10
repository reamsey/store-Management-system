package com.storesaas.business.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Stable domain error codes for Business Service.
 */
public enum BusinessErrorCode implements ErrorCode {

    BUSINESS_NOT_FOUND("BUSINESS_NOT_FOUND", HttpStatus.NOT_FOUND, "Business not found"),
    BUSINESS_EMAIL_EXISTS("BUSINESS_EMAIL_EXISTS", HttpStatus.CONFLICT, "Owner email is already registered"),
    BUSINESS_ALREADY_SUSPENDED("BUSINESS_ALREADY_SUSPENDED", HttpStatus.CONFLICT, "Business is already suspended"),
    BUSINESS_ALREADY_ACTIVE("BUSINESS_ALREADY_ACTIVE", HttpStatus.CONFLICT, "Business is already active"),

    BRANCH_NOT_FOUND("BUSINESS_BRANCH_NOT_FOUND", HttpStatus.NOT_FOUND, "Branch not found"),
    BRANCH_CODE_EXISTS("BUSINESS_BRANCH_CODE_EXISTS", HttpStatus.CONFLICT, "Branch code already exists"),
    BRANCH_HQ_DELETE_FORBIDDEN("BUSINESS_BRANCH_HQ_DELETE_FORBIDDEN", HttpStatus.CONFLICT, "Cannot delete headquarters branch"),

    SETTINGS_NOT_FOUND("BUSINESS_SETTINGS_NOT_FOUND", HttpStatus.NOT_FOUND, "Business settings not found");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    BusinessErrorCode(String code, HttpStatus status, String defaultMessage) {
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
