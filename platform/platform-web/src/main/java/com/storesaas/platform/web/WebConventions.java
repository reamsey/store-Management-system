package com.storesaas.platform.web;

/**
 * Shared REST API route and header conventions.
 */
public final class WebConventions {

    public static final String API_V1_PREFIX = "/api/v1";
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private WebConventions() {
    }
}
