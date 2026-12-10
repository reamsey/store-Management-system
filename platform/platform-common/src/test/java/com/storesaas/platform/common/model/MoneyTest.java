package com.storesaas.platform.common.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void normalizesScaleByCurrency() {
        Money usd = Money.usd(new BigDecimal("12.345"));
        Money khr = Money.khr(new BigDecimal("4100.6"));

        assertThat(usd.amount()).isEqualByComparingTo("12.35");
        assertThat(usd.currency()).isEqualTo("USD");
        assertThat(khr.amount()).isEqualByComparingTo("4101");
        assertThat(khr.currency()).isEqualTo("KHR");
    }

    @Test
    void supportsArithmeticWithinSameCurrency() {
        Money a = Money.usd(new BigDecimal("10.00"));
        Money b = Money.usd(new BigDecimal("2.50"));

        assertThat(a.add(b)).isEqualTo(Money.usd(new BigDecimal("12.50")));
        assertThat(a.subtract(b)).isEqualTo(Money.usd(new BigDecimal("7.50")));
        assertThat(a.multiply(new BigDecimal("3"))).isEqualTo(Money.usd(new BigDecimal("30.00")));
    }

    @Test
    void rejectsCurrencyMismatchAndUnsupportedCurrencies() {
        Money usd = Money.usd(BigDecimal.TEN);
        Money khr = Money.khr(new BigDecimal("40000"));

        assertThatThrownBy(() -> usd.add(khr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");

        assertThatThrownBy(() -> Money.of(BigDecimal.ONE, "EUR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported currency");
    }
}
