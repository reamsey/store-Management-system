package com.storesaas.subscription.plan.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.subscription.common.domain.SubscriptionErrorCode;
import com.storesaas.subscription.plan.api.PlanDtos.PlanDto;
import com.storesaas.subscription.plan.api.PlanDtos.PlanFeatureInput;
import com.storesaas.subscription.plan.api.PlanDtos.SavePlanRequest;
import com.storesaas.subscription.plan.domain.BillingCycle;
import com.storesaas.subscription.plan.domain.Plan;
import com.storesaas.subscription.plan.domain.PlanFeature;
import com.storesaas.subscription.plan.domain.PlanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PlanService {

    public static final String DEFAULT_TRIAL_PLAN_CODE = "STARTER";

    private final PlanRepository planRepository;
    private final PlanMapper planMapper;

    public PlanService(PlanRepository planRepository, PlanMapper planMapper) {
        this.planRepository = planRepository;
        this.planMapper = planMapper;
    }

    @Transactional
    public void ensureDefaultPlansSeeded() {
        if (planRepository.count() > 0) {
            return;
        }
        saveSeed("STARTER", "Starter", "Single-branch retail POS starter plan", new BigDecimal("19.00"), 1, 500, 5,
                List.of(
                        feature("POS_CHECKOUT", "POS Checkout & Receipts", true),
                        feature("MULTI_BRANCH_TRANSFERS", "Multi-Branch Stock Transfers", false)));
        saveSeed("GROWTH", "Growth", "Multi-branch store operations with inventory and reporting", new BigDecimal("49.00"), 5, 5000, 25,
                List.of(
                        feature("POS_CHECKOUT", "POS Checkout & Receipts", true),
                        feature("MULTI_BRANCH_TRANSFERS", "Multi-Branch Stock Transfers", true)));
        saveSeed("ENTERPRISE", "Enterprise", "High-volume multi-store retail chains", new BigDecimal("129.00"), 50, 100000, 250,
                List.of(
                        feature("POS_CHECKOUT", "POS Checkout & Receipts", true),
                        feature("MULTI_BRANCH_TRANSFERS", "Multi-Branch Stock Transfers", true),
                        feature("CUSTOM_ROLES", "Custom RBAC Roles", true)));
    }

    @Transactional
    public List<PlanDto> listPlans(boolean activeOnly) {
        ensureDefaultPlansSeeded();
        return planRepository.findAllByOrderByPriceAsc().stream()
                .filter(p -> !activeOnly || p.isActive())
                .map(planMapper::toDto)
                .toList();
    }

    @Transactional
    public PlanDto createPlan(SavePlanRequest request) {
        ensureDefaultPlansSeeded();
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (planRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(SubscriptionErrorCode.PLAN_CODE_EXISTS, "Plan code already exists: " + code);
        }
        Plan plan = new Plan();
        applyRequest(plan, request, code);
        return planMapper.toDto(planRepository.save(plan));
    }

    @Transactional
    public PlanDto updatePlan(UUID id, SavePlanRequest request) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new BusinessException(SubscriptionErrorCode.PLAN_NOT_FOUND));
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (!plan.getCode().equalsIgnoreCase(code) && planRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(SubscriptionErrorCode.PLAN_CODE_EXISTS, "Plan code already exists: " + code);
        }
        applyRequest(plan, request, code);
        return planMapper.toDto(planRepository.save(plan));
    }

    @Transactional
    public Plan resolveDefaultTrialPlan() {
        ensureDefaultPlansSeeded();
        return planRepository.findByCodeIgnoreCase(DEFAULT_TRIAL_PLAN_CODE)
                .or(() -> planRepository.findAllByOrderByPriceAsc().stream().findFirst())
                .orElseThrow(() -> new BusinessException(SubscriptionErrorCode.PLAN_NOT_FOUND, "No SaaS plans available"));
    }

    private void applyRequest(Plan plan, SavePlanRequest request, String normalizedCode) {
        plan.setCode(normalizedCode);
        plan.setName(request.name().trim());
        plan.setDescription(request.description() == null ? null : request.description().trim());
        plan.setPrice(request.price());
        plan.setCurrency(request.currency().trim().toUpperCase(Locale.ROOT));
        plan.setBillingCycle(request.billingCycle());
        plan.setMaxBranches(request.maxBranches());
        plan.setMaxProducts(request.maxProducts());
        plan.setMaxStaff(request.maxStaff());
        plan.setActive(request.active());

        plan.getFeatures().clear();
        if (request.features() != null) {
            for (PlanFeatureInput f : request.features()) {
                plan.addFeature(feature(
                        f.featureCode().trim().toUpperCase(Locale.ROOT),
                        f.name().trim(),
                        f.enabled()));
            }
        }
    }

    private void saveSeed(
            String code,
            String name,
            String description,
            BigDecimal price,
            int maxBranches,
            int maxProducts,
            int maxStaff,
            List<PlanFeature> features) {
        Plan plan = new Plan();
        plan.setCode(code);
        plan.setName(name);
        plan.setDescription(description);
        plan.setPrice(price);
        plan.setCurrency("USD");
        plan.setBillingCycle(BillingCycle.MONTHLY);
        plan.setMaxBranches(maxBranches);
        plan.setMaxProducts(maxProducts);
        plan.setMaxStaff(maxStaff);
        plan.setActive(true);
        plan.setFeatures(features);
        planRepository.save(plan);
    }

    private PlanFeature feature(String code, String name, boolean enabled) {
        PlanFeature feature = new PlanFeature();
        feature.setFeatureCode(code);
        feature.setName(name);
        feature.setEnabled(enabled);
        return feature;
    }
}
