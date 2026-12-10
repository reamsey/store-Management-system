package com.storesaas.business.business.api;

import com.storesaas.business.branch.api.BranchDtos.BranchResponse;
import com.storesaas.business.business.domain.BusinessStatus;
import com.storesaas.business.settings.api.BusinessSettingsDtos.BusinessSettingsResponse;
import com.storesaas.platform.validation.ValidCurrency;
import com.storesaas.platform.validation.ValidPhone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class BusinessDtos {

    private BusinessDtos() {
    }

    public record RegisterBusinessRequest(
            @NotBlank @Size(max = 200) String businessName,
            @Size(max = 64) String taxId,
            @ValidCurrency String defaultCurrency,
            @NotBlank @Size(max = 150) String ownerName,
            @NotBlank @Email @Size(max = 200) String ownerEmail,
            @ValidPhone String phone,
            @Size(max = 200) String initialBranchName,
            @Size(max = 32) String initialBranchCode,
            @Size(max = 500) String initialBranchAddress) {
    }

    public record UpdateBusinessRequest(
            @NotBlank @Size(max = 200) String name,
            UUID logoMediaId,
            @Size(max = 64) String taxId,
            @NotBlank @ValidCurrency String defaultCurrency,
            @NotBlank @Size(max = 150) String ownerName,
            @NotBlank @Email @Size(max = 200) String ownerEmail,
            @ValidPhone String phone) {
    }

    public record BusinessResponse(
            UUID id,
            String businessId,
            String name,
            UUID logoMediaId,
            String taxId,
            String defaultCurrency,
            BusinessStatus status,
            String ownerUserId,
            String ownerName,
            String ownerEmail,
            String phone,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record BusinessRegistrationResponse(
            BusinessResponse business,
            BranchResponse defaultBranch,
            BusinessSettingsResponse settings) {
    }
}
