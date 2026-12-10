package com.storesaas.platform.common.util;

import java.util.Objects;

/**
 * Lightweight argument precondition helpers.
 */
public final class Guard {

    private Guard() {
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        return Objects.requireNonNull(value, fieldName + " must not be null");
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }
}
