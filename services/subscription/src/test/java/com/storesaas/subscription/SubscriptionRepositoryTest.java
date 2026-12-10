package com.storesaas.subscription;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import com.storesaas.subscription.plan.domain.BillingCycle;
import com.storesaas.subscription.plan.domain.Plan;
import com.storesaas.subscription.plan.domain.PlanRepository;
import com.storesaas.subscription.subscription.domain.Subscription;
import com.storesaas.subscription.subscription.domain.SubscriptionRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:subscription_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class SubscriptionRepositoryTest {

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesSubscriptionsByBusinessId() {
        Plan plan = new Plan();
        plan.setCode("STARTER");
        plan.setName("Starter");
        plan.setPrice(new BigDecimal("19.00"));
        plan.setCurrency("USD");
        plan.setBillingCycle(BillingCycle.MONTHLY);
        plan.setMaxBranches(1);
        plan.setMaxProducts(500);
        plan.setMaxStaff(5);
        plan = planRepository.saveAndFlush(plan);

        UUID biz1SubId;
        try (var _ = TenantContext.openScope("biz-sub-h2-1")) {
            Subscription sub = new Subscription();
            sub.setPlan(plan);
            sub.setStatus(SubscriptionStatus.TRIAL);
            sub.setCurrentPeriodStart(Instant.now());
            sub.setCurrentPeriodEnd(Instant.now().plus(14, ChronoUnit.DAYS));
            sub = subscriptionRepository.saveAndFlush(sub);
            biz1SubId = sub.getId();
        }

        try (var _ = TenantContext.openScope("biz-sub-h2-2")) {
            Subscription sub2 = new Subscription();
            sub2.setPlan(plan);
            sub2.setStatus(SubscriptionStatus.ACTIVE);
            sub2.setCurrentPeriodStart(Instant.now());
            sub2.setCurrentPeriodEnd(Instant.now().plus(30, ChronoUnit.DAYS));
            subscriptionRepository.saveAndFlush(sub2);

            entityManager.clear();

            assertThat(subscriptionRepository.findById(biz1SubId)).isEmpty();
            assertThat(subscriptionRepository.existsById(biz1SubId)).isFalse();
            assertThat(subscriptionRepository.findAll())
                    .extracting(Subscription::getBusinessId)
                    .containsExactly("biz-sub-h2-2");
        }
    }
}
