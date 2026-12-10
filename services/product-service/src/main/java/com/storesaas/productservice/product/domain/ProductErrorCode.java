package com.storesaas.productservice.product.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Stable domain error codes for Product Service.
 */
public enum ProductErrorCode implements ErrorCode {

    CATEGORY_NOT_FOUND("PRODUCT_CATEGORY_NOT_FOUND", HttpStatus.NOT_FOUND, "Category not found"),
    CATEGORY_SLUG_EXISTS("PRODUCT_CATEGORY_SLUG_EXISTS", HttpStatus.CONFLICT, "Category slug already exists"),
    CATEGORY_HAS_CHILDREN("PRODUCT_CATEGORY_HAS_CHILDREN", HttpStatus.CONFLICT, "Category has child categories"),
    CATEGORY_IN_USE("PRODUCT_CATEGORY_IN_USE", HttpStatus.CONFLICT, "Category is referenced by products"),
    CATEGORY_CYCLE_DETECTED("PRODUCT_CATEGORY_CYCLE", HttpStatus.BAD_REQUEST, "Category parent cannot create a cycle"),

    BRAND_NOT_FOUND("PRODUCT_BRAND_NOT_FOUND", HttpStatus.NOT_FOUND, "Brand not found"),
    BRAND_NAME_EXISTS("PRODUCT_BRAND_NAME_EXISTS", HttpStatus.CONFLICT, "Brand name already exists"),
    BRAND_IN_USE("PRODUCT_BRAND_IN_USE", HttpStatus.CONFLICT, "Brand is referenced by products"),

    PRODUCT_NOT_FOUND("PRODUCT_NOT_FOUND", HttpStatus.NOT_FOUND, "Product not found"),
    VARIANT_NOT_FOUND("PRODUCT_VARIANT_NOT_FOUND", HttpStatus.NOT_FOUND, "Product variant not found"),
    VARIANT_SKU_EXISTS("PRODUCT_VARIANT_SKU_EXISTS", HttpStatus.CONFLICT, "SKU already exists for this business"),

    BARCODE_NOT_FOUND("PRODUCT_BARCODE_NOT_FOUND", HttpStatus.NOT_FOUND, "Barcode not found"),
    BARCODE_EXISTS("PRODUCT_BARCODE_EXISTS", HttpStatus.CONFLICT, "Barcode already exists for this business"),

    PRICE_NOT_FOUND("PRODUCT_PRICE_NOT_FOUND", HttpStatus.NOT_FOUND, "Price not found"),
    PRICE_CURRENCY_EXISTS("PRODUCT_PRICE_CURRENCY_EXISTS", HttpStatus.CONFLICT, "Price already exists for variant and currency");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    ProductErrorCode(String code, HttpStatus status, String defaultMessage) {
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
