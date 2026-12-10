package com.storesaas.partner.supplier.api;

import com.storesaas.partner.common.domain.PartnerStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class SupplierDtos {

    private SupplierDtos() {
    }

    public record SaveSupplierRequest(
            @NotBlank @Size(min = 2, max = 64) String code,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 32) String phone,
            @Email @Size(max = 200) String email,
            @Size(max = 255) String address,
            @Size(max = 64) String taxId,
            PartnerStatus status) {
    }

    public record SupplierDto(
            UUID id,
            String businessId,
            String code,
            String name,
            String phone,
            String email,
            String address,
            String taxId,
            PartnerStatus status,
            Instant createdAt,
            Instant updatedAt) {
    }
}
