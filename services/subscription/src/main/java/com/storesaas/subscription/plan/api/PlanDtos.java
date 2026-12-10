package com.storesaas.subscription.plan.api;

import com.storesaas.subscription.plan.domain.BillingCycle;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class PlanDtos {

    private PlanDtos() {
    }

    public record PlanFeatureDto(
            UUID id,
            String featureCode,
            String name,
            boolean enabled) {
    }

    public record PlanFeatureInput(
            @NotBlank @Size(max = 80) String featureCode,
            @NotBlank @Size(max = 120) String name,
            boolean enabled) {
    }

    public record PlanDto(
            UUID id,
            String code,
            String name,
            String description,
            BigDecimal price,
            String currency,
            BillingCycle billingCycle,
            int maxBranches,
            int maxProducts,
            int maxStaff,
            boolean active,
            List<PlanFeatureDto> features) {
    }

    public record SavePlanRequest(
            @NotBlank @Size(min = 2, max = 64) String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 255) String description,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @NotBlank @Size(min = 3, max = 3) String currency,
            @NotNull BillingCycle billingCycle,
            @Min(1) int maxBranches,
            @Min(1) int maxProducts,
            @Min(1) int maxStaff,
            boolean active,
            @Valid List<PlanFeatureInput> features) {
    }
}
