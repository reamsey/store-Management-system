package com.storesaas.business.business.api;

import com.storesaas.business.business.api.BusinessDtos.BusinessRegistrationResponse;
import com.storesaas.business.business.api.BusinessDtos.RegisterBusinessRequest;
import com.storesaas.business.business.application.BusinessService;
import com.storesaas.platform.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public merchant onboarding endpoint creating a trial business, default HQ branch, and initial settings.
 */
@RestController
@RequestMapping("/public/v1/businesses")
@Tag(name = "Public Business Registration", description = "Public tenant signup endpoint")
public class PublicBusinessController {

    private final BusinessService businessService;

    public PublicBusinessController(BusinessService businessService) {
        this.businessService = businessService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new business tenant, default branch, and settings")
    public ApiResponse<BusinessRegistrationResponse> register(@Valid @RequestBody RegisterBusinessRequest request) {
        return ApiResponse.created(businessService.register(request));
    }
}
