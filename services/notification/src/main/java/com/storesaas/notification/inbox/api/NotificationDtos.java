package com.storesaas.notification.inbox.api;

import com.storesaas.notification.inbox.domain.NotificationSeverity;

import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationDto(
            UUID id,
            String recipientRole,
            String targetUserId,
            String eventType,
            String title,
            String message,
            NotificationSeverity severity,
            String referenceType,
            UUID referenceId,
            boolean readFlag,
            Instant readAt,
            Instant createdAt) {
    }

    public record UnreadCountDto(long unreadCount) {
    }

    public record MarkAllReadResponse(int updatedCount) {
    }
}
