package com.storesaas.business.settings.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BusinessSettingsDtos {

    private BusinessSettingsDtos() {
    }

    public record UpdateBusinessSettingsRequest(
            @Size(max = 500) String receiptFooter,
            @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000") BigDecimal taxRate,
            @Min(0) int lowStockDefaultThreshold,
            boolean allowNegativeStock) {
    }

    public record BusinessSettingsResponse(
            UUID id,
            String businessId,
            String receiptFooter,
            BigDecimal taxRate,
            int lowStockDefaultThreshold,
            boolean allowNegativeStock,
            Instant createdAt,
            Instant updatedAt) {
    }
}
