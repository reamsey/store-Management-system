package com.storesaas.inventory.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum InventoryErrorCode implements ErrorCode {

    LOCATION_NOT_FOUND("INVENTORY_LOCATION_NOT_FOUND", HttpStatus.NOT_FOUND, "Warehouse location not found"),
    LOCATION_CODE_EXISTS("INVENTORY_LOCATION_CODE_EXISTS", HttpStatus.CONFLICT, "Location code already exists in this business"),
    INSUFFICIENT_STOCK("INVENTORY_INSUFFICIENT_STOCK", HttpStatus.CONFLICT, "Insufficient available stock for requested operation"),
    SAME_TRANSFER_LOCATION("INVENTORY_SAME_TRANSFER_LOCATION", HttpStatus.BAD_REQUEST, "Source and destination locations must differ"),
    STOCK_COUNT_NOT_FOUND("INVENTORY_STOCK_COUNT_NOT_FOUND", HttpStatus.NOT_FOUND, "Stock count session not found"),
    STOCK_COUNT_ALREADY_APPROVED("INVENTORY_STOCK_COUNT_ALREADY_APPROVED", HttpStatus.CONFLICT, "Stock count is already approved");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    InventoryErrorCode(String code, HttpStatus status, String defaultMessage) {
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
