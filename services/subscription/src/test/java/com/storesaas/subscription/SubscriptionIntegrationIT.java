package com.storesaas.subscription;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.subscription.plan.domain.PlanRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private KafkaEventPublisher kafkaEventPublisher;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndStartsTrialOnBusinessCreatedEvent() throws Exception {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();
        assertThat(planRepository.findAllByOrderByPriceAsc()).hasSize(3);

        String businessId = "biz-sub-pg-1";
        EventEnvelope<Map<String, Object>> event = new EventEnvelope<>(
                UUID.randomUUID(),
                "business.created.v1",
                1,
                Instant.now(),
                businessId,
                "corr-sub-it-1",
                Map.of("businessId", businessId));

        kafkaEventPublisher.publish("business.events", event).get();

        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            if (subscriptionRepository.findByBusinessId(businessId).isPresent()) {
                break;
            }
            Thread.sleep(250);
        }

        var sub = subscriptionRepository.findByBusinessId(businessId);
        assertThat(sub).isPresent();
        assertThat(sub.get().getStatus()).isEqualTo(SubscriptionStatus.TRIAL);
    }
}
