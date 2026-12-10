package com.storesaas.user.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Stable domain error codes for User Service.
 */
public enum UserErrorCode implements ErrorCode {

    USER_NOT_FOUND("USER_NOT_FOUND", HttpStatus.NOT_FOUND, "User profile not found"),
    USER_EMAIL_EXISTS("USER_EMAIL_EXISTS", HttpStatus.CONFLICT, "Email is already registered"),
    USER_USERNAME_EXISTS("USER_USERNAME_EXISTS", HttpStatus.CONFLICT, "Username is already registered"),
    USER_ALREADY_DISABLED("USER_ALREADY_DISABLED", HttpStatus.CONFLICT, "User is already disabled"),
    USER_ALREADY_ACTIVE("USER_ALREADY_ACTIVE", HttpStatus.CONFLICT, "User is already active"),
    USER_SELF_DISABLE_FORBIDDEN("USER_SELF_DISABLE_FORBIDDEN", HttpStatus.CONFLICT, "You cannot disable your own account"),
    KEYCLOAK_PROVISIONING_FAILED("USER_KEYCLOAK_PROVISIONING_FAILED", HttpStatus.BAD_GATEWAY, "Failed to sync user with Keycloak");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    UserErrorCode(String code, HttpStatus status, String defaultMessage) {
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
