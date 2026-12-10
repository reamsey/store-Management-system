package com.storesaas.business.business.api;

import com.storesaas.business.business.api.BusinessDtos.BusinessResponse;
import com.storesaas.business.business.api.BusinessDtos.UpdateBusinessRequest;
import com.storesaas.business.business.application.BusinessService;
import com.storesaas.platform.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tenant-scoped endpoints for reading and updating the authenticated store business profile.
 */
@RestController
@RequestMapping("/v1/businesses")
@Tag(name = "Business Profile", description = "Current tenant business profile endpoints")
public class BusinessController {

    private final BusinessService businessService;

    public BusinessController(BusinessService businessService) {
        this.businessService = businessService;
    }

    @GetMapping("/current")
    @Operation(summary = "Get current tenant business profile")
    public ApiResponse<BusinessResponse> getCurrent() {
        return ApiResponse.ok(businessService.getCurrent());
    }

    @PutMapping("/current")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Update current tenant business profile")
    public ApiResponse<BusinessResponse> updateCurrent(@Valid @RequestBody UpdateBusinessRequest request) {
        return ApiResponse.ok(businessService.updateCurrent(request));
    }
}
