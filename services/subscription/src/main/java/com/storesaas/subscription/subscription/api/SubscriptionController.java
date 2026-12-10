package com.storesaas.subscription.subscription.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.ChangePlanRequest;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.EntitlementCheckRequest;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.EntitlementCheckResponse;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.SubscriptionDto;
import com.storesaas.subscription.subscription.application.SubscriptionService;
import com.storesaas.subscription.subscription.domain.SubscriptionStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/v1/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ApiResponse<PageResponse<SubscriptionDto>> listAll(
            @RequestParam(required = false) SubscriptionStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(subscriptionService.listAll(status, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/current")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<SubscriptionDto> current() {
        return ApiResponse.ok(subscriptionService.getCurrentSubscription());
    }

    @PostMapping("/current/change-plan")
    @PreAuthorize("hasAnyRole('OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<SubscriptionDto> changePlan(@Valid @RequestBody ChangePlanRequest request) {
        return ApiResponse.ok(subscriptionService.changePlan(request));
    }

    @PostMapping("/current/cancel")
    @PreAuthorize("hasAnyRole('OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<SubscriptionDto> cancel() {
        return ApiResponse.ok(subscriptionService.cancelCurrentSubscription());
    }

    @PostMapping("/entitlements/check")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<EntitlementCheckResponse> checkEntitlement(
            @Valid @RequestBody EntitlementCheckRequest request) {
        return ApiResponse.ok(subscriptionService.checkEntitlement(request));
    }
}
