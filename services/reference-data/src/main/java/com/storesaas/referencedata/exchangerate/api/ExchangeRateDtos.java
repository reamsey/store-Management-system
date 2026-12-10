package com.storesaas.referencedata.exchangerate.api;

import com.storesaas.platform.validation.ValidCurrency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ExchangeRateDtos {

    private ExchangeRateDtos() {
    }

    public record CreateExchangeRateRequest(
            @NotBlank @ValidCurrency String fromCurrency,
            @NotBlank @ValidCurrency String toCurrency,
            @NotNull @DecimalMin("0.000001") BigDecimal rate,
            @NotNull LocalDate effectiveDate,
            Boolean active) {
    }

    public record UpdateExchangeRateRequest(
            @NotBlank @ValidCurrency String fromCurrency,
            @NotBlank @ValidCurrency String toCurrency,
            @NotNull @DecimalMin("0.000001") BigDecimal rate,
            @NotNull LocalDate effectiveDate,
            Boolean active) {
    }

    public record ExchangeRateResponse(
            UUID id,
            String businessId,
            String fromCurrency,
            String toCurrency,
            BigDecimal rate,
            LocalDate effectiveDate,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
