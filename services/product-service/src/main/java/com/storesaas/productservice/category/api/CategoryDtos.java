package com.storesaas.productservice.category.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CategoryDtos {

    private CategoryDtos() {
    }

    public record CreateCategoryRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 140) String slug,
            @Size(max = 2000) String description,
            UUID parentId,
            Boolean active) {
    }

    public record UpdateCategoryRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 140) String slug,
            @Size(max = 2000) String description,
            UUID parentId,
            Boolean active) {
    }

    public record CategoryResponse(
            UUID id,
            String businessId,
            String name,
            String slug,
            String description,
            UUID parentId,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record CategoryTreeResponse(
            UUID id,
            String name,
            String slug,
            String description,
            UUID parentId,
            boolean active,
            List<CategoryTreeResponse> children) {
    }
}
