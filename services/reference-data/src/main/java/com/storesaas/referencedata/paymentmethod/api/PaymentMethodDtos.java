package com.storesaas.referencedata.paymentmethod.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class PaymentMethodDtos {

    private PaymentMethodDtos() {
    }

    public record CreatePaymentMethodRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            Boolean requiresReference,
            Boolean active) {
    }

    public record UpdatePaymentMethodRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            Boolean requiresReference,
            Boolean active) {
    }

    public record PaymentMethodResponse(
            UUID id,
            String code,
            String nameEn,
            String nameKm,
            boolean requiresReference,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
