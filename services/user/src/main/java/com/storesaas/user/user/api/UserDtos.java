package com.storesaas.user.user.api;

import com.storesaas.platform.validation.ValidPhone;
import com.storesaas.user.user.domain.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 120) String username,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Email @Size(max = 200) String email,
            @ValidPhone String phone,
            @Size(min = 8, max = 128) String temporaryPassword,
            UUID avatarMediaId,
            List<UUID> branchIds,
            UUID primaryBranchId) {
    }

    public record UpdateUserRequest(
            @NotBlank @Size(max = 150) String name,
            @ValidPhone String phone,
            UUID avatarMediaId,
            List<UUID> branchIds,
            UUID primaryBranchId) {
    }

    public record BranchAssignmentResponse(
            UUID branchId,
            boolean primaryBranch) {
    }

    public record UserResponse(
            UUID id,
            String businessId,
            String keycloakUserId,
            String username,
            String name,
            String phone,
            String email,
            UUID avatarMediaId,
            boolean platformAdmin,
            UserStatus status,
            List<BranchAssignmentResponse> branches,
            Instant createdAt,
            Instant updatedAt) {
    }
}
