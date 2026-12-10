package com.storesaas.sales.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum SalesErrorCode implements ErrorCode {

    SHIFT_NOT_FOUND("SALES_SHIFT_NOT_FOUND", HttpStatus.NOT_FOUND, "Cashier shift not found"),
    SHIFT_ALREADY_OPEN("SALES_SHIFT_ALREADY_OPEN", HttpStatus.CONFLICT, "Cashier already has an open shift for this branch"),
    SHIFT_ALREADY_CLOSED("SALES_SHIFT_ALREADY_CLOSED", HttpStatus.CONFLICT, "Shift is already closed"),
    SHIFT_REQUIRED("SALES_SHIFT_REQUIRED", HttpStatus.CONFLICT, "An open cashier shift is required to complete a sale"),
    ORDER_NOT_FOUND("SALES_ORDER_NOT_FOUND", HttpStatus.NOT_FOUND, "Sale order not found"),
    INVALID_ORDER_STATE("SALES_INVALID_ORDER_STATE", HttpStatus.CONFLICT, "Invalid sale order state transition"),
    PRODUCT_PRICING_UNAVAILABLE("SALES_PRODUCT_PRICING_UNAVAILABLE", HttpStatus.BAD_GATEWAY, "Failed to resolve authoritative product price"),
    PAYMENT_INITIATION_FAILED("SALES_PAYMENT_INITIATION_FAILED", HttpStatus.BAD_GATEWAY, "Failed to initiate payment for sale"),
    RECEIPT_NOT_FOUND("SALES_RECEIPT_NOT_FOUND", HttpStatus.NOT_FOUND, "Receipt not found");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    SalesErrorCode(String code, HttpStatus status, String defaultMessage) {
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
