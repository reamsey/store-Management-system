package com.storesaas.subscription.subscription.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.subscription.common.application.PaginationSupport;
import com.storesaas.subscription.common.domain.SubscriptionErrorCode;
import com.storesaas.subscription.events.infrastructure.SubscriptionEventPublisher;
import com.storesaas.subscription.plan.application.PlanService;
import com.storesaas.subscription.plan.domain.BillingCycle;
import com.storesaas.subscription.plan.domain.Plan;
import com.storesaas.subscription.plan.domain.PlanFeature;
import com.storesaas.subscription.plan.domain.PlanRepository;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.ChangePlanRequest;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.EntitlementCheckRequest;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.EntitlementCheckResponse;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.SubscriptionDto;
import com.storesaas.subscription.subscription.domain.EntitlementMetric;
import com.storesaas.subscription.subscription.domain.InvoiceStatus;
import com.storesaas.subscription.subscription.domain.Subscription;
import com.storesaas.subscription.subscription.domain.SubscriptionInvoice;
import com.storesaas.subscription.subscription.domain.SubscriptionInvoiceRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionRepository;
import com.storesaas.subscription.subscription.domain.SubscriptionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionInvoiceRepository invoiceRepository;
    private final PlanRepository planRepository;
    private final PlanService planService;
    private final SubscriptionMapper subscriptionMapper;
    private final SubscriptionEventPublisher eventPublisher;
    private final int trialDays;
    private final int expiringLookaheadDays;

    public SubscriptionService(
            SubscriptionRepository subscriptionRepository,
            SubscriptionInvoiceRepository invoiceRepository,
            PlanRepository planRepository,
            PlanService planService,
            SubscriptionMapper subscriptionMapper,
            SubscriptionEventPublisher eventPublisher,
            @Value("${subscription.trial-days:14}") int trialDays,
            @Value("${subscription.expiring-lookahead-days:3}") int expiringLookaheadDays) {
        this.subscriptionRepository = subscriptionRepository;
        this.invoiceRepository = invoiceRepository;
        this.planRepository = planRepository;
        this.planService = planService;
        this.subscriptionMapper = subscriptionMapper;
        this.eventPublisher = eventPublisher;
        this.trialDays = trialDays;
        this.expiringLookaheadDays = expiringLookaheadDays;
    }

    @Transactional
    public SubscriptionDto startTrialForCurrentTenant() {
        String businessId = TenantContext.requireBusinessId();
        var existing = subscriptionRepository.findByBusinessId(businessId);
        if (existing.isPresent()) {
            Subscription sub = existing.get();
            return subscriptionMapper.toDto(sub, invoiceRepository.findBySubscriptionIdOrderByIssuedAtDesc(sub.getId()));
        }

        Plan trialPlan = planService.resolveDefaultTrialPlan();
        Instant now = Instant.now();
        Instant trialEnd = now.plus(trialDays, ChronoUnit.DAYS);

        Subscription subscription = new Subscription();
        subscription.setBusinessId(businessId);
        subscription.setPlan(trialPlan);
        subscription.setStatus(SubscriptionStatus.TRIAL);
        subscription.setCurrentPeriodStart(now);
        subscription.setCurrentPeriodEnd(trialEnd);
        subscription.setTrialEndsAt(trialEnd);
        subscription.setAutoRenew(true);
        Subscription saved = subscriptionRepository.save(subscription);

        SubscriptionInvoice invoice = new SubscriptionInvoice();
        invoice.setBusinessId(businessId);
        invoice.setSubscription(saved);
        invoice.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        invoice.setAmount(BigDecimal.ZERO.setScale(2));
        invoice.setCurrency(trialPlan.getCurrency());
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setIssuedAt(now);
        invoice.setDueAt(now);
        invoice.setPaidAt(now);
        invoiceRepository.save(invoice);

        eventPublisher.publishChanged(saved);
        return subscriptionMapper.toDto(saved, List.of(invoice));
    }

    @Transactional(readOnly = true)
    public SubscriptionDto getCurrentSubscription() {
        Subscription sub = requireCurrentSubscription();
        List<SubscriptionInvoice> invoices = invoiceRepository.findBySubscriptionIdOrderByIssuedAtDesc(sub.getId());
        return subscriptionMapper.toDto(sub, invoices);
    }

    @Transactional
    public SubscriptionDto changePlan(ChangePlanRequest request) {
        String businessId = TenantContext.requireBusinessId();
        planService.ensureDefaultPlansSeeded();
        Plan targetPlan = planRepository.findByCodeIgnoreCase(request.planCode().trim())
                .orElseThrow(() -> new BusinessException(SubscriptionErrorCode.PLAN_NOT_FOUND));
        if (!targetPlan.isActive()) {
            throw new BusinessException(SubscriptionErrorCode.PLAN_INACTIVE);
        }

        Instant now = Instant.now();
        Instant periodEnd = targetPlan.getBillingCycle() == BillingCycle.YEARLY
                ? now.plus(365, ChronoUnit.DAYS)
                : now.plus(30, ChronoUnit.DAYS);

        Subscription subscription = subscriptionRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    Subscription s = new Subscription();
                    s.setBusinessId(businessId);
                    return s;
                });
        subscription.setPlan(targetPlan);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(now);
        subscription.setCurrentPeriodEnd(periodEnd);
        subscription.setTrialEndsAt(null);
        subscription.setAutoRenew(request.autoRenew() == null || request.autoRenew());
        Subscription saved = subscriptionRepository.save(subscription);

        SubscriptionInvoice invoice = new SubscriptionInvoice();
        invoice.setBusinessId(businessId);
        invoice.setSubscription(saved);
        invoice.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        invoice.setAmount(targetPlan.getPrice());
        invoice.setCurrency(targetPlan.getCurrency());
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setIssuedAt(now);
        invoice.setDueAt(now);
        invoice.setPaidAt(now);
        invoiceRepository.save(invoice);

        eventPublisher.publishChanged(saved);
        return subscriptionMapper.toDto(saved, invoiceRepository.findBySubscriptionIdOrderByIssuedAtDesc(saved.getId()));
    }

    @Transactional
    public SubscriptionDto cancelCurrentSubscription() {
        Subscription subscription = requireCurrentSubscription();
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setAutoRenew(false);
        Subscription saved = subscriptionRepository.save(subscription);
        eventPublisher.publishChanged(saved);
        return subscriptionMapper.toDto(saved, invoiceRepository.findBySubscriptionIdOrderByIssuedAtDesc(saved.getId()));
    }

    @Transactional(readOnly = true)
    public EntitlementCheckResponse checkEntitlement(EntitlementCheckRequest request) {
        Subscription sub = requireCurrentSubscription();
        Plan plan = sub.getPlan();
        int limit = resolveLimit(plan, request.metric());
        int increment = request.requestedIncrement() == null ? 1 : request.requestedIncrement();

        boolean activeStatus = sub.getStatus() == SubscriptionStatus.TRIAL
                || sub.getStatus() == SubscriptionStatus.ACTIVE;
        boolean withinQuota = request.currentUsage() + increment <= limit;

        boolean featureEnabled = true;
        if (request.featureCode() != null && !request.featureCode().isBlank()) {
            String targetFeature = request.featureCode().trim().toUpperCase(Locale.ROOT);
            featureEnabled = plan.getFeatures().stream()
                    .filter(f -> f.getFeatureCode().equalsIgnoreCase(targetFeature))
                    .map(PlanFeature::isEnabled)
                    .findFirst()
                    .orElse(false);
        }

        boolean allowed = activeStatus && withinQuota && featureEnabled;
        String reason = "OK";
        if (!activeStatus) {
            reason = "Subscription is " + sub.getStatus();
        } else if (!withinQuota) {
            reason = "Quota exceeded for " + request.metric() + " (limit=" + limit + ")";
        } else if (!featureEnabled) {
            reason = "Feature disabled on plan " + plan.getCode() + ": " + request.featureCode();
        }

        return new EntitlementCheckResponse(
                allowed,
                plan.getCode(),
                sub.getStatus(),
                request.metric(),
                limit,
                request.currentUsage(),
                Math.max(0, limit - request.currentUsage()),
                featureEnabled,
                reason);
    }

    @Transactional(readOnly = true)
    public PageResponse<SubscriptionDto> listAll(SubscriptionStatus status, PageRequestParams params) {
        Page<Subscription> page = subscriptionRepository.findAllFiltered(status, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, s -> subscriptionMapper.toDto(s, List.of()));
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional(readOnly = true)
    public int detectExpiringSubscriptions() {
        Instant now = Instant.now();
        Instant cutoff = now.plus(expiringLookaheadDays, ChronoUnit.DAYS);
        List<Subscription> expiring = subscriptionRepository.findExpiringBetween(
                List.of(SubscriptionStatus.TRIAL, SubscriptionStatus.ACTIVE),
                now,
                cutoff);
        for (Subscription subscription : expiring) {
            eventPublisher.publishExpiring(subscription);
        }
        if (!expiring.isEmpty()) {
            log.info("Detected {} expiring subscriptions within {} days", expiring.size(), expiringLookaheadDays);
        }
        return expiring.size();
    }

    private Subscription requireCurrentSubscription() {
        String businessId = TenantContext.requireBusinessId();
        return subscriptionRepository.findByBusinessId(businessId)
                .orElseThrow(() -> new BusinessException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND));
    }

    private int resolveLimit(Plan plan, EntitlementMetric metric) {
        return switch (metric) {
            case MAX_BRANCHES -> plan.getMaxBranches();
            case MAX_PRODUCTS -> plan.getMaxProducts();
            case MAX_STAFF -> plan.getMaxStaff();
        };
    }
}
