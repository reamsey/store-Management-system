package com.storesaas.referencedata.exchangerate.infrastructure;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Domain event payload emitted for {@code reference.exchange-rate-changed.v1}.
 */
public record ExchangeRateChangedPayload(
        UUID exchangeRateId,
        String fromCurrency,
        String toCurrency,
        BigDecimal rate,
        LocalDate effectiveDate,
        boolean active,
        Instant occurredAt) {
}
