package com.storesaas.subscription.subscription.api;

import com.storesaas.subscription.plan.api.PlanDtos.PlanDto;
import com.storesaas.subscription.subscription.domain.EntitlementMetric;
import com.storesaas.subscription.subscription.domain.InvoiceStatus;
import com.storesaas.subscription.subscription.domain.SubscriptionStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SubscriptionDtos {

    private SubscriptionDtos() {
    }

    public record ChangePlanRequest(
            @NotBlank String planCode,
            Boolean autoRenew) {
    }

    public record EntitlementCheckRequest(
            @NotNull EntitlementMetric metric,
            @Min(0) int currentUsage,
            @Min(1) Integer requestedIncrement,
            String featureCode) {
    }

    public record EntitlementCheckResponse(
            boolean allowed,
            String planCode,
            SubscriptionStatus subscriptionStatus,
            EntitlementMetric metric,
            int limit,
            int currentUsage,
            int remaining,
            boolean featureEnabled,
            String reason) {
    }

    public record InvoiceDto(
            UUID id,
            String invoiceNumber,
            BigDecimal amount,
            String currency,
            InvoiceStatus status,
            Instant issuedAt,
            Instant dueAt,
            Instant paidAt) {
    }

    public record SubscriptionDto(
            UUID id,
            String businessId,
            PlanDto plan,
            SubscriptionStatus status,
            Instant currentPeriodStart,
            Instant currentPeriodEnd,
            Instant trialEndsAt,
            boolean autoRenew,
            List<InvoiceDto> invoices,
            Instant createdAt,
            Instant updatedAt) {
    }
}
