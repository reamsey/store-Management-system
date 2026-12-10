package com.storesaas.accesscontrol.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Stable domain error codes for Access Control Service.
 */
public enum AccessControlErrorCode implements ErrorCode {

    ROLE_NOT_FOUND("ACCESS_CONTROL_ROLE_NOT_FOUND", HttpStatus.NOT_FOUND, "Role not found"),
    ROLE_CODE_EXISTS("ACCESS_CONTROL_ROLE_CODE_EXISTS", HttpStatus.CONFLICT, "Role code already exists in this business"),
    PERMISSION_NOT_FOUND("ACCESS_CONTROL_PERMISSION_NOT_FOUND", HttpStatus.BAD_REQUEST, "One or more permission codes do not exist"),
    ASSIGNMENT_NOT_FOUND("ACCESS_CONTROL_ASSIGNMENT_NOT_FOUND", HttpStatus.NOT_FOUND, "Staff role assignment not found"),
    ASSIGNMENT_EXISTS("ACCESS_CONTROL_ASSIGNMENT_EXISTS", HttpStatus.CONFLICT, "Staff member already holds this role assignment"),
    ROLE_INACTIVE("ACCESS_CONTROL_ROLE_INACTIVE", HttpStatus.CONFLICT, "Cannot assign an inactive role"),
    SYSTEM_ROLE_LOCKED("ACCESS_CONTROL_SYSTEM_ROLE_LOCKED", HttpStatus.CONFLICT, "System role code cannot be modified or deactivated"),
    FORBIDDEN_ROLE_ASSIGNMENT("ACCESS_CONTROL_FORBIDDEN_ROLE_ASSIGNMENT", HttpStatus.FORBIDDEN, "Only a store owner or platform admin may assign or revoke the OWNER role");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    AccessControlErrorCode(String code, HttpStatus status, String defaultMessage) {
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
