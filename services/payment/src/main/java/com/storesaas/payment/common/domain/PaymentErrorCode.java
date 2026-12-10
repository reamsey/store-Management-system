package com.storesaas.payment.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum PaymentErrorCode implements ErrorCode {

    PAYMENT_NOT_FOUND("PAYMENT_NOT_FOUND", HttpStatus.NOT_FOUND, "Payment not found"),
    INVALID_PAYMENT_STATE("PAYMENT_INVALID_STATE", HttpStatus.CONFLICT, "Invalid payment state transition"),
    REFUND_EXCEEDS_AMOUNT("PAYMENT_REFUND_EXCEEDS_AMOUNT", HttpStatus.CONFLICT, "Refund amount exceeds refundable payment balance");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    PaymentErrorCode(String code, HttpStatus status, String defaultMessage) {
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
