package com.storesaas.subscription;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.platform.event.InMemoryProcessedEventStore;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.subscription.events.infrastructure.BusinessCreatedListener;
import com.storesaas.subscription.events.infrastructure.SubscriptionEventPublisher;
import com.storesaas.subscription.plan.application.PlanMapper;
import com.storesaas.subscription.plan.application.PlanService;
import com.storesaas.subscription.plan.domain.BillingCycle;
import com.storesaas.subscription.plan.domain.Plan;
import com.storesaas.subscription.plan.domain.PlanFeature;
import com.storesaas.subscription.plan.domain.PlanRepository;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.ChangePlanRequest;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.EntitlementCheckRequest;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.EntitlementCheckResponse;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.SubscriptionDto;
import com.storesaas.subscription.subscription.application.SubscriptionMapper;
import com.storesaas.subscription.subscription.application.SubscriptionService;
import com.storesaas.subscription.subscription.domain.EntitlementMetric;
import com.storesaas.subscription.subscription.domain.Subscription;
import com.storesaas.subscription.subscription.domain.SubscriptionInvoiceRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubscriptionServiceUnitTest {

    private final PlanMapper planMapper = Mappers.getMapper(PlanMapper.class);
    private final SubscriptionMapper subscriptionMapper = Mappers.getMapper(SubscriptionMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void startsTrialChecksEntitlementsAndDetectsExpiringSubscriptions() {
        ReflectionTestUtils.setField(subscriptionMapper, "planMapper", planMapper);
        PlanRepository planRepository = mock(PlanRepository.class);
        SubscriptionRepository subscriptionRepository = mock(SubscriptionRepository.class);
        SubscriptionInvoiceRepository invoiceRepository = mock(SubscriptionInvoiceRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);

        Plan starter = buildPlan("STARTER", 1, 500, 5, false);
        Plan growth = buildPlan("GROWTH", 5, 5000, 25, true);

        when(planRepository.count()).thenReturn(2L);
        when(planRepository.findByCodeIgnoreCase("STARTER")).thenReturn(Optional.of(starter));
        when(planRepository.findByCodeIgnoreCase("GROWTH")).thenReturn(Optional.of(growth));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            if (s.getId() == null) {
                s.setId(UUID.randomUUID());
            }
            return s;
        });

        PlanService planService = new PlanService(planRepository, planMapper);
        SubscriptionEventPublisher eventPublisher = new SubscriptionEventPublisher(publisherProvider, "subscription.events");
        SubscriptionService service = new SubscriptionService(
                subscriptionRepository, invoiceRepository, planRepository, planService,
                subscriptionMapper, eventPublisher, 14, 3);

        try (var _ = TenantContext.openScope("biz-sub-u1")) {
            when(subscriptionRepository.findByBusinessId("biz-sub-u1")).thenReturn(Optional.empty());
            SubscriptionDto trial = service.startTrialForCurrentTenant();
            assertThat(trial.status()).isEqualTo(SubscriptionStatus.TRIAL);
            assertThat(trial.plan().code()).isEqualTo("STARTER");

            Subscription persistedTrial = new Subscription();
            persistedTrial.setId(trial.id());
            persistedTrial.setBusinessId("biz-sub-u1");
            persistedTrial.setPlan(starter);
            persistedTrial.setStatus(SubscriptionStatus.TRIAL);
            persistedTrial.setCurrentPeriodEnd(Instant.now().plus(2, ChronoUnit.DAYS));
            when(subscriptionRepository.findByBusinessId("biz-sub-u1")).thenReturn(Optional.of(persistedTrial));

            EntitlementCheckResponse blockedBranch = service.checkEntitlement(
                    new EntitlementCheckRequest(EntitlementMetric.MAX_BRANCHES, 1, 1, null));
            assertThat(blockedBranch.allowed()).isFalse();

            EntitlementCheckResponse blockedFeature = service.checkEntitlement(
                    new EntitlementCheckRequest(EntitlementMetric.MAX_PRODUCTS, 10, 1, "MULTI_BRANCH_TRANSFERS"));
            assertThat(blockedFeature.allowed()).isFalse();
            assertThat(blockedFeature.featureEnabled()).isFalse();

            SubscriptionDto upgraded = service.changePlan(new ChangePlanRequest("GROWTH", true));
            assertThat(upgraded.status()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(upgraded.plan().code()).isEqualTo("GROWTH");

            when(subscriptionRepository.findExpiringBetween(any(), any(), any()))
                    .thenReturn(List.of(persistedTrial));
            int expiringCount = service.detectExpiringSubscriptions();
            assertThat(expiringCount).isEqualTo(1);
            verify(kafkaPublisher, times(3)).publish(eq("subscription.events"), any());
        }
    }

    @Test
    void deduplicatesBusinessCreatedEvents() {
        SubscriptionService subscriptionService = mock(SubscriptionService.class);
        IdempotentEventConsumer idempotentConsumer = new IdempotentEventConsumer(new InMemoryProcessedEventStore());
        BusinessCreatedListener listener = new BusinessCreatedListener(
                new ObjectMapper(),
                idempotentConsumer,
                subscriptionService);

        String eventJson = """
                {
                  "eventId": "%s",
                  "type": "business.created.v1",
                  "version": 1,
                  "occurredAt": "2026-12-10T01:00:00Z",
                  "businessId": "biz-sub-evt-1",
                  "payload": {}
                }
                """.formatted(UUID.randomUUID());

        listener.onBusinessEvent(eventJson);
        listener.onBusinessEvent(eventJson);

        verify(subscriptionService, times(1)).startTrialForCurrentTenant();
    }

    private Plan buildPlan(String code, int maxBranches, int maxProducts, int maxStaff, boolean multiBranch) {
        Plan plan = new Plan();
        plan.setId(UUID.randomUUID());
        plan.setCode(code);
        plan.setName(code);
        plan.setPrice(new BigDecimal("19.00"));
        plan.setCurrency("USD");
        plan.setBillingCycle(BillingCycle.MONTHLY);
        plan.setMaxBranches(maxBranches);
        plan.setMaxProducts(maxProducts);
        plan.setMaxStaff(maxStaff);
        plan.setActive(true);
        PlanFeature f = new PlanFeature();
        f.setFeatureCode("MULTI_BRANCH_TRANSFERS");
        f.setName("Multi-branch");
        f.setEnabled(multiBranch);
        plan.addFeature(f);
        return plan;
    }
}
