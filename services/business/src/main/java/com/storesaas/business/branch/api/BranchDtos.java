package com.storesaas.business.branch.api;

import com.storesaas.business.branch.domain.BranchStatus;
import com.storesaas.platform.validation.ValidPhone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class BranchDtos {

    private BranchDtos() {
    }

    public record CreateBranchRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 500) String address,
            @ValidPhone String phone) {
    }

    public record UpdateBranchRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 500) String address,
            @ValidPhone String phone,
            BranchStatus status) {
    }

    public record BranchResponse(
            UUID id,
            String businessId,
            String code,
            String name,
            String address,
            String phone,
            boolean headquarters,
            BranchStatus status,
            Instant createdAt,
            Instant updatedAt) {
    }
}
