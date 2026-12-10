package com.storesaas.referencedata.unit.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class UnitDtos {

    private UnitDtos() {
    }

    public record CreateUnitRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            @Size(max = 32) String baseUnitCode,
            @NotNull @DecimalMin("0.000001") BigDecimal conversionToBase,
            Boolean active) {
    }

    public record UpdateUnitRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            @Size(max = 32) String baseUnitCode,
            @NotNull @DecimalMin("0.000001") BigDecimal conversionToBase,
            Boolean active) {
    }

    public record UnitResponse(
            UUID id,
            String code,
            String nameEn,
            String nameKm,
            String baseUnitCode,
            BigDecimal conversionToBase,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
