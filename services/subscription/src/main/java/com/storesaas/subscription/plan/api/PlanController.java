package com.storesaas.subscription.plan.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.subscription.plan.api.PlanDtos.PlanDto;
import com.storesaas.subscription.plan.api.PlanDtos.SavePlanRequest;
import com.storesaas.subscription.plan.application.PlanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/subscriptions/plans")
public class PlanController {

    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<PlanDto>> list(@RequestParam(defaultValue = "true") boolean activeOnly) {
        return ApiResponse.ok(planService.listPlans(activeOnly));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<PlanDto> create(@Valid @RequestBody SavePlanRequest request) {
        return ApiResponse.ok(planService.createPlan(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<PlanDto> update(@PathVariable UUID id, @Valid @RequestBody SavePlanRequest request) {
        return ApiResponse.ok(planService.updatePlan(id, request));
    }
}
