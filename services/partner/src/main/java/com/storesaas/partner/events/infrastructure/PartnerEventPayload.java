package com.storesaas.partner.events.infrastructure;

import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.common.domain.PartnerType;

import java.time.Instant;
import java.util.UUID;

/**
 * Event payload emitted for {@code partner.created.v1} and {@code partner.updated.v1}.
 */
public record PartnerEventPayload(
        UUID partnerId,
        PartnerType partnerType,
        String code,
        String name,
        String phone,
        String email,
        PartnerStatus status,
        Instant occurredAt) {
}
