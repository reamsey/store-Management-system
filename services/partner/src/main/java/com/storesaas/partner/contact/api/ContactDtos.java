package com.storesaas.partner.contact.api;

import com.storesaas.partner.common.domain.PartnerType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ContactDtos {

    private ContactDtos() {
    }

    public record SaveContactPersonRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 100) String roleTitle,
            @Size(max = 32) String phone,
            @Email @Size(max = 200) String email,
            boolean primaryContact) {
    }

    public record ContactPersonDto(
            UUID id,
            String businessId,
            PartnerType partnerType,
            UUID partnerId,
            String name,
            String roleTitle,
            String phone,
            String email,
            boolean primaryContact,
            Instant createdAt,
            Instant updatedAt) {
    }
}
