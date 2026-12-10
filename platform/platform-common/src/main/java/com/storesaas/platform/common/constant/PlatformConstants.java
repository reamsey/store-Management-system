package com.storesaas.platform.common.constant;

import java.util.Set;

/**
 * Shared constants across all Store Management SaaS microservices and platform libraries.
 */
public final class PlatformConstants {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_BUSINESS_ID = "businessId";
    public static final String MDC_USER_ID = "userId";

    public static final String CLAIM_BUSINESS_ID = "business_id";
    public static final String CLAIM_BRANCH_IDS = "branch_ids";
    public static final String CLAIM_REALM_ACCESS = "realm_access";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_PREFERRED_USERNAME = "preferred_username";
    public static final String CLAIM_EMAIL = "email";

    public static final String CURRENCY_USD = "USD";
    public static final String CURRENCY_KHR = "KHR";
    public static final Set<String> SUPPORTED_CURRENCIES = Set.of(CURRENCY_USD, CURRENCY_KHR);

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private PlatformConstants() {
    }
}
