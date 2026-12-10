package com.storesaas.referencedata.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Stable domain error codes for Reference Data Service.
 */
public enum ReferenceDataErrorCode implements ErrorCode {

    UNIT_NOT_FOUND("REF_UNIT_NOT_FOUND", HttpStatus.NOT_FOUND, "Unit not found"),
    UNIT_CODE_EXISTS("REF_UNIT_CODE_EXISTS", HttpStatus.CONFLICT, "Unit code already exists"),

    PRODUCT_TYPE_NOT_FOUND("REF_PRODUCT_TYPE_NOT_FOUND", HttpStatus.NOT_FOUND, "Product type not found"),
    PRODUCT_TYPE_CODE_EXISTS("REF_PRODUCT_TYPE_CODE_EXISTS", HttpStatus.CONFLICT, "Product type code already exists"),

    PAYMENT_METHOD_NOT_FOUND("REF_PAYMENT_METHOD_NOT_FOUND", HttpStatus.NOT_FOUND, "Payment method not found"),
    PAYMENT_METHOD_CODE_EXISTS("REF_PAYMENT_METHOD_CODE_EXISTS", HttpStatus.CONFLICT, "Payment method code already exists"),

    CURRENCY_NOT_FOUND("REF_CURRENCY_NOT_FOUND", HttpStatus.NOT_FOUND, "Currency not found"),
    CURRENCY_CODE_EXISTS("REF_CURRENCY_CODE_EXISTS", HttpStatus.CONFLICT, "Currency code already exists"),

    STATUS_NOT_FOUND("REF_STATUS_NOT_FOUND", HttpStatus.NOT_FOUND, "Status not found"),
    STATUS_EXISTS("REF_STATUS_EXISTS", HttpStatus.CONFLICT, "Status already exists for domain and code"),

    EXCHANGE_RATE_NOT_FOUND("REF_EXCHANGE_RATE_NOT_FOUND", HttpStatus.NOT_FOUND, "Exchange rate not found"),
    EXCHANGE_RATE_EXISTS("REF_EXCHANGE_RATE_EXISTS", HttpStatus.CONFLICT, "Exchange rate already exists for currency pair and effective date"),
    EXCHANGE_RATE_INVALID_PAIR("REF_EXCHANGE_RATE_INVALID_PAIR", HttpStatus.BAD_REQUEST, "From and to currencies must be different");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    ReferenceDataErrorCode(String code, HttpStatus status, String defaultMessage) {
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
