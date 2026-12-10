package com.storesaas.referencedata.status.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class StatusDtos {

    private StatusDtos() {
    }

    public record CreateStatusRequest(
            @NotBlank @Size(max = 64) String domain,
            @NotBlank @Size(max = 64) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            Integer sortOrder,
            Boolean active) {
    }

    public record UpdateStatusRequest(
            @NotBlank @Size(max = 64) String domain,
            @NotBlank @Size(max = 64) String code,
            @NotBlank @Size(max = 120) String nameEn,
            @NotBlank @Size(max = 120) String nameKm,
            Integer sortOrder,
            Boolean active) {
    }

    public record StatusResponse(
            UUID id,
            String domain,
            String code,
            String nameEn,
            String nameKm,
            int sortOrder,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
