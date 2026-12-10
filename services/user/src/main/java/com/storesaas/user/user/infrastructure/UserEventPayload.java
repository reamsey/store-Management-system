package com.storesaas.user.user.infrastructure;

import com.storesaas.user.user.domain.UserStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Event payload emitted for {@code user.created.v1} and {@code user.disabled.v1}.
 */
public record UserEventPayload(
        UUID userProfileId,
        String keycloakUserId,
        String username,
        String name,
        String email,
        UserStatus status,
        List<UUID> branchIds,
        Instant occurredAt) {
}
