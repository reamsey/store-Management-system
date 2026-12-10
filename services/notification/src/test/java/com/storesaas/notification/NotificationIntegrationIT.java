package com.storesaas.notification;

import com.storesaas.notification.inbox.application.NotificationService;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.web.PageRequestParams;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private KafkaEventPublisher kafkaEventPublisher;

    @Autowired
    private NotificationService notificationService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void consumesLowStockAndPaymentEventsAndPersistsNotifications() throws Exception {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        String businessId = "biz-notif-pg-1";
        UUID productId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        kafkaEventPublisher.publish("inventory.events", new EventEnvelope<>(
                UUID.randomUUID(),
                "inventory.stock-low.v1",
                1,
                Instant.now(),
                businessId,
                "corr-notif-it-1",
                Map.of(
                        "productId", productId.toString(),
                        "available", 2.000,
                        "reorderLevel", 5.000))).get();

        kafkaEventPublisher.publish("payment.events", new EventEnvelope<>(
                UUID.randomUUID(),
                "payment.payment-failed.v1",
                1,
                Instant.now(),
                businessId,
                "corr-notif-it-2",
                Map.of(
                        "paymentId", paymentId.toString(),
                        "amount", 49.00,
                        "currency", "USD",
                        "failureReason", "KHQR expired"))).get();

        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            try (var _ = TenantContext.openScope(businessId)) {
                if (notificationService.getUnreadCount().unreadCount() >= 2) {
                    break;
                }
            }
            Thread.sleep(250);
        }

        try (var _ = TenantContext.openScope(businessId)) {
            assertThat(notificationService.getUnreadCount().unreadCount()).isEqualTo(2);
            var list = notificationService.list(true, PageRequestParams.defaults());
            assertThat(list.content()).hasSize(2);
        }
    }
}
