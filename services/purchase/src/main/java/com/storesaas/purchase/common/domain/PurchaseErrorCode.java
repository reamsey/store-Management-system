package com.storesaas.purchase.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PurchaseErrorCode implements ErrorCode {

    ORDER_NOT_FOUND("PURCHASE_ORDER_NOT_FOUND", HttpStatus.NOT_FOUND, "Purchase order not found"),
    RECEIPT_NOT_FOUND("PURCHASE_RECEIPT_NOT_FOUND", HttpStatus.NOT_FOUND, "Goods receipt not found"),
    RETURN_NOT_FOUND("PURCHASE_RETURN_NOT_FOUND", HttpStatus.NOT_FOUND, "Purchase return not found"),
    INVALID_STATE_TRANSITION("PURCHASE_INVALID_STATE_TRANSITION", HttpStatus.CONFLICT, "Invalid purchase state transition"),
    OVER_RECEIVING("PURCHASE_OVER_RECEIVING", HttpStatus.CONFLICT, "Received quantity exceeds remaining ordered quantity"),
    INVALID_LINE_ITEM("PURCHASE_INVALID_LINE_ITEM", HttpStatus.BAD_REQUEST, "Line product does not match purchase order"),
    SUPPLIER_VALIDATION_FAILED("PURCHASE_SUPPLIER_VALIDATION_FAILED", HttpStatus.BAD_REQUEST, "Supplier validation failed"),
    PRODUCT_VALIDATION_FAILED("PURCHASE_PRODUCT_VALIDATION_FAILED", HttpStatus.BAD_REQUEST, "Product validation failed"),
    REMOTE_SERVICE_UNAVAILABLE("PURCHASE_REMOTE_SERVICE_UNAVAILABLE", HttpStatus.BAD_GATEWAY, "Dependent service unavailable");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    PurchaseErrorCode(String code, HttpStatus status, String defaultMessage) {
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
