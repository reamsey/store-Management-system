package com.storesaas.partner.customer.api;

import com.storesaas.partner.common.domain.PartnerStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record SaveCustomerRequest(
            @NotBlank @Size(min = 2, max = 64) String code,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 32) String phone,
            @Email @Size(max = 200) String email,
            @Size(max = 255) String address,
            @Size(max = 64) String taxId,
            @DecimalMin("0.00") BigDecimal creditLimit,
            @Size(min = 3, max = 3) String currency,
            PartnerStatus status) {
    }

    public record QuickCreateCustomerRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 32) String phone,
            @Email @Size(max = 200) String email) {
    }

    public record CustomerDto(
            UUID id,
            String businessId,
            String code,
            String name,
            String phone,
            String email,
            String address,
            String taxId,
            BigDecimal creditLimit,
            String currency,
            PartnerStatus status,
            Instant createdAt,
            Instant updatedAt) {
    }
}
