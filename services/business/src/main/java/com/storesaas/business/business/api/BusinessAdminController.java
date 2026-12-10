package com.storesaas.business.business.api;

import com.storesaas.business.business.api.BusinessDtos.BusinessResponse;
import com.storesaas.business.business.application.BusinessService;
import com.storesaas.business.business.domain.BusinessStatus;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Platform administration endpoints for listing, suspending, and activating tenant businesses.
 */
@RestController
@RequestMapping("/v1/admin/businesses")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
@Tag(name = "Platform Business Admin", description = "Cross-tenant business management for PLATFORM_ADMIN")
public class BusinessAdminController {

    private final BusinessService businessService;

    public BusinessAdminController(BusinessService businessService) {
        this.businessService = businessService;
    }

    @GetMapping
    @Operation(summary = "List all businesses (PLATFORM_ADMIN)")
    public ApiResponse<PageResponse<BusinessResponse>> list(
            @RequestParam(required = false) BusinessStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(businessService.listAll(status, PageRequestParams.of(page, size, sortBy, direction)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get business by ID (PLATFORM_ADMIN)")
    public ApiResponse<BusinessResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(businessService.getByIdAdmin(id));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend business (PLATFORM_ADMIN)")
    public ApiResponse<BusinessResponse> suspend(@PathVariable UUID id) {
        return ApiResponse.ok(businessService.suspend(id));
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate business (PLATFORM_ADMIN)")
    public ApiResponse<BusinessResponse> activate(@PathVariable UUID id) {
        return ApiResponse.ok(businessService.activate(id));
    }
}
