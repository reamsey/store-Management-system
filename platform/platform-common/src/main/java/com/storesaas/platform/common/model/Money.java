package com.storesaas.platform.common.model;

import com.storesaas.platform.common.constant.PlatformConstants;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Immutable monetary value object backed by {@link BigDecimal} and an explicit ISO currency code.
 * Normalizes scale to 2 decimals for {@code USD} and 0 decimals for {@code KHR}.
 */
public record Money(BigDecimal amount, String currency) {

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        String normalizedCurrency = currency.trim().toUpperCase();
        if (!PlatformConstants.SUPPORTED_CURRENCIES.contains(normalizedCurrency)) {
            throw new IllegalArgumentException("Unsupported currency: " + currency);
        }
        int targetScale = PlatformConstants.CURRENCY_KHR.equals(normalizedCurrency) ? 0 : 2;
        amount = amount.setScale(targetScale, RoundingMode.HALF_UP);
        currency = normalizedCurrency;
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public static Money usd(BigDecimal amount) {
        return new Money(amount, PlatformConstants.CURRENCY_USD);
    }

    public static Money khr(BigDecimal amount) {
        return new Money(amount, PlatformConstants.CURRENCY_KHR);
    }

    public static Money zero(String currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money multiply(BigDecimal factor) {
        Objects.requireNonNull(factor, "factor must not be null");
        return new Money(amount.multiply(factor), currency);
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    public boolean isNegative() {
        return amount.compareTo(BigDecimal.ZERO) < 0;
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "other money must not be null");
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Currency mismatch: expected %s but got %s".formatted(currency, other.currency));
        }
    }
}
