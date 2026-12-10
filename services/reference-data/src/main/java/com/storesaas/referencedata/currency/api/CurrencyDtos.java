package com.storesaas.referencedata.currency.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class CurrencyDtos {

    private CurrencyDtos() {
    }

    public record CreateCurrencyRequest(
            @NotBlank @Size(min = 3, max = 3) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            @NotBlank @Size(max = 10) String symbol,
            @Min(0) @Max(6) int decimals,
            Boolean active) {
    }

    public record UpdateCurrencyRequest(
            @NotBlank @Size(min = 3, max = 3) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            @NotBlank @Size(max = 10) String symbol,
            @Min(0) @Max(6) int decimals,
            Boolean active) {
    }

    public record CurrencyResponse(
            UUID id,
            String code,
            String nameEn,
            String nameKm,
            String symbol,
            int decimals,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
