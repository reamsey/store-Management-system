package com.storesaas.accesscontrol.staff.api;

import java.time.Instant;
import java.util.UUID;

public final class StaffDtos {

    private StaffDtos() {
    }

    public record StaffMemberDto(
            UUID id,
            String businessId,
            UUID userProfileId,
            String keycloakUserId,
            String username,
            String name,
            String email,
            String status,
            Instant createdAt,
            Instant updatedAt) {
    }
}
