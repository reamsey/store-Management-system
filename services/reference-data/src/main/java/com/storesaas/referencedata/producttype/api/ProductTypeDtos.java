package com.storesaas.referencedata.producttype.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ProductTypeDtos {

    private ProductTypeDtos() {
    }

    public record CreateProductTypeRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            @Size(max = 500) String description,
            Boolean active) {
    }

    public record UpdateProductTypeRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            @Size(max = 500) String description,
            Boolean active) {
    }

    public record ProductTypeResponse(
            UUID id,
            String code,
            String nameEn,
            String nameKm,
            String description,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
