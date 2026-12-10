package com.storesaas.notification;

import com.storesaas.notification.delivery.domain.NotificationChannel;
import com.storesaas.notification.delivery.infrastructure.InAppNotificationChannel;
import com.storesaas.notification.delivery.infrastructure.LoggingEmailNotificationChannel;
import com.storesaas.notification.delivery.infrastructure.NotificationSseHub;
import com.storesaas.notification.events.infrastructure.NotificationEventListener;
import com.storesaas.notification.inbox.application.NotificationMapper;
import com.storesaas.notification.inbox.application.NotificationService;
import com.storesaas.notification.inbox.domain.Notification;
import com.storesaas.notification.inbox.domain.NotificationRepository;
import com.storesaas.notification.inbox.domain.NotificationSeverity;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.platform.event.ProcessedEventStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceUnitTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void dispatchesNotificationsAcrossChannelsAndTracksSseSubscribers() {
        NotificationRepository repository = mock(NotificationRepository.class);
        when(repository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(UUID.randomUUID());
            return n;
        });

        NotificationSseHub sseHub = new NotificationSseHub(60_000L);
        List<NotificationChannel> channels = List.of(
                new InAppNotificationChannel(sseHub),
                new LoggingEmailNotificationChannel());

        NotificationService service = new NotificationService(
                repository,
                Mappers.getMapper(NotificationMapper.class),
                channels,
                sseHub);

        try (var _ = TenantContext.openScope("biz-notif-1")) {
            var emitter = service.subscribeStream();
            assertThat(sseHub.activeSubscribers("biz-notif-1")).isEqualTo(1);
            assertThat(emitter).isNotNull();

            var dto = service.recordAndDispatch(
                    "inventory.stock-low.v1",
                    "STORE_OWNER",
                    null,
                    "Low Stock Alert",
                    "Product below reorder level",
                    NotificationSeverity.WARNING,
                    "PRODUCT",
                    UUID.randomUUID());

            assertThat(dto.eventType()).isEqualTo("inventory.stock-low.v1");
            assertThat(dto.severity()).isEqualTo(NotificationSeverity.WARNING);
            assertThat(dto.readFlag()).isFalse();
        }
    }

    @Test
    void deduplicatesKafkaEventsAcrossChannels() throws Exception {
        Set<UUID> seen = new HashSet<>();
        ProcessedEventStore store = (eventId, eventType, processedAt) -> seen.add(eventId);
        IdempotentEventConsumer idempotentConsumer = new IdempotentEventConsumer(store);

        NotificationService notificationService = mock(NotificationService.class);
        ObjectMapper objectMapper = new ObjectMapper();
        NotificationEventListener listener = new NotificationEventListener(
                objectMapper, idempotentConsumer, notificationService);

        UUID eventId = UUID.randomUUID();
        EventEnvelope<Object> envelope = new EventEnvelope<>(
                eventId,
                "inventory.stock-low.v1",
                1,
                Instant.now(),
                "biz-notif-dup",
                "corr-notif-1",
                Map.of(
                        "productId", UUID.randomUUID().toString(),
                        "available", 2.0,
                        "reorderLevel", 5.0));

        String raw = objectMapper.writeValueAsString(envelope);
        listener.onInventoryEvent(raw);
        listener.onInventoryEvent(raw);

        verify(notificationService, times(1)).recordAndDispatch(
                any(), any(), any(), any(), any(), any(), any(), any());
    }
}
