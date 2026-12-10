package com.storesaas.accesscontrol.role.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RoleDtos {

    private RoleDtos() {
    }

    public record CreateRoleRequest(
            @NotBlank
            @Size(min = 2, max = 64)
            @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_\\-]*$", message = "Role code must be alphanumeric with _ or -")
            String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 255) String description,
            @NotEmpty List<@NotBlank String> permissionCodes) {
    }

    public record UpdateRoleRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 255) String description,
            Boolean active,
            List<@NotBlank String> permissionCodes) {
    }

    public record RoleDto(
            UUID id,
            String businessId,
            String code,
            String name,
            String description,
            boolean systemRole,
            boolean active,
            List<String> permissionCodes,
            Instant createdAt,
            Instant updatedAt) {
    }
}
