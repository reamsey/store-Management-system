package com.storesaas.accesscontrol.assignment.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AssignmentDtos {

    private AssignmentDtos() {
    }

    public record AssignRoleRequest(
            @NotBlank @Size(max = 128) String userId,
            @NotNull UUID roleId,
            UUID branchId) {
    }

    public record AssignmentDto(
            UUID id,
            String businessId,
            String userId,
            UUID userProfileId,
            UUID roleId,
            String roleCode,
            String roleName,
            UUID branchId,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record EffectivePermissionsDto(
            String userId,
            String businessId,
            UUID branchId,
            List<String> roles,
            List<String> permissions) {
    }
}
