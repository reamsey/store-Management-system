package com.storesaas.business.business.infrastructure;

import com.storesaas.business.branch.domain.BranchStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Event payload emitted for {@code branch.created.v1}.
 */
public record BranchCreatedPayload(
        UUID branchId,
        String code,
        String name,
        boolean headquarters,
        BranchStatus status,
        Instant occurredAt) {
}
