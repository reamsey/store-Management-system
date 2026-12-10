package com.storesaas.accesscontrol.events.infrastructure;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Event payload emitted for {@code role.changed.v1}.
 */
public record RoleChangedPayload(
        UUID roleId,
        String roleCode,
        String roleName,
        String changeType,
        List<String> permissionCodes,
        String targetUserId,
        UUID branchId,
        Instant occurredAt) {
}
