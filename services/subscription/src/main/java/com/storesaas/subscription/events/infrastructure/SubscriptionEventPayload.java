package com.storesaas.subscription.events.infrastructure;

import com.storesaas.subscription.subscription.domain.SubscriptionStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Event payload emitted for {@code subscription.changed.v1} and {@code subscription.expiring.v1}.
 */
public record SubscriptionEventPayload(
        UUID subscriptionId,
        String businessId,
        String planCode,
        SubscriptionStatus status,
        Instant currentPeriodEnd,
        Instant trialEndsAt,
        Instant occurredAt) {
}
