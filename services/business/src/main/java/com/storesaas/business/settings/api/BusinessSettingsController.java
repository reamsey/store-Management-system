package com.storesaas.business.settings.api;

import com.storesaas.business.settings.api.BusinessSettingsDtos.BusinessSettingsResponse;
import com.storesaas.business.settings.api.BusinessSettingsDtos.UpdateBusinessSettingsRequest;
import com.storesaas.business.settings.application.BusinessSettingsService;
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
 * REST endpoints for tenant-scoped business operational settings.
 */
@RestController
@RequestMapping("/v1/business-settings")
@Tag(name = "Business Settings", description = "Tenant-scoped receipt, tax, and inventory defaults")
public class BusinessSettingsController {

    private final BusinessSettingsService settingsService;

    public BusinessSettingsController(BusinessSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @Operation(summary = "Get current business settings")
    public ApiResponse<BusinessSettingsResponse> getCurrent() {
        return ApiResponse.ok(settingsService.getCurrent());
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Update current business settings")
    public ApiResponse<BusinessSettingsResponse> updateCurrent(
            @Valid @RequestBody UpdateBusinessSettingsRequest request) {
        return ApiResponse.ok(settingsService.updateCurrent(request));
    }
}
