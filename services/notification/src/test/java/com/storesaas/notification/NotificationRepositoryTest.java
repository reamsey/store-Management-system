package com.storesaas.notification;

import com.storesaas.notification.inbox.domain.Notification;
import com.storesaas.notification.inbox.domain.NotificationRepository;
import com.storesaas.notification.inbox.domain.NotificationSeverity;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:notification_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class NotificationRepositoryTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesNotificationsByBusinessId() {
        try (var _ = TenantContext.openScope("biz-notif-tenant-1")) {
            Notification n1 = new Notification();
            n1.setEventType("inventory.stock-low.v1");
            n1.setTitle("Low Stock A");
            n1.setMessage("Low stock alert for A");
            n1.setSeverity(NotificationSeverity.WARNING);
            notificationRepository.saveAndFlush(n1);
        }

        try (var _ = TenantContext.openScope("biz-notif-tenant-2")) {
            Notification n2 = new Notification();
            n2.setEventType("payment.payment-failed.v1");
            n2.setTitle("Payment Failed B");
            n2.setMessage("Payment failed for B");
            n2.setSeverity(NotificationSeverity.CRITICAL);
            notificationRepository.saveAndFlush(n2);

            entityManager.clear();

            assertThat(notificationRepository.countUnread()).isEqualTo(1);
            assertThat(notificationRepository.findFiltered(false, PageRequest.of(0, 10)).getContent())
                    .extracting(Notification::getTitle)
                    .containsExactly("Payment Failed B");
        }
    }
}
