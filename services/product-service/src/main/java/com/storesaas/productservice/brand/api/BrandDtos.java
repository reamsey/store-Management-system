package com.storesaas.productservice.brand.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class BrandDtos {

    private BrandDtos() {
    }

    public record CreateBrandRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 2000) String description,
            UUID logoMediaId,
            Boolean active) {
    }

    public record UpdateBrandRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 2000) String description,
            UUID logoMediaId,
            Boolean active) {
    }

    public record BrandResponse(
            UUID id,
            String businessId,
            String name,
            String description,
            UUID logoMediaId,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
