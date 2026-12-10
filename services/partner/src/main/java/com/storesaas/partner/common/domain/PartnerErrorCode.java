package com.storesaas.partner.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PartnerErrorCode implements ErrorCode {

    SUPPLIER_NOT_FOUND("PARTNER_SUPPLIER_NOT_FOUND", HttpStatus.NOT_FOUND, "Supplier not found"),
    SUPPLIER_CODE_EXISTS("PARTNER_SUPPLIER_CODE_EXISTS", HttpStatus.CONFLICT, "Supplier code already exists in this business"),
    CUSTOMER_NOT_FOUND("PARTNER_CUSTOMER_NOT_FOUND", HttpStatus.NOT_FOUND, "Customer not found"),
    CUSTOMER_CODE_EXISTS("PARTNER_CUSTOMER_CODE_EXISTS", HttpStatus.CONFLICT, "Customer code already exists in this business");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    PartnerErrorCode(String code, HttpStatus status, String defaultMessage) {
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
