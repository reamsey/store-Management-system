package com.storesaas.referencedata.paymentmethod.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.CreatePaymentMethodRequest;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.PaymentMethodResponse;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.UpdatePaymentMethodRequest;
import com.storesaas.referencedata.paymentmethod.application.PaymentMethodService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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

/**
 * REST endpoints for global payment methods.
 */
@RestController
@RequestMapping("/v1/payment-methods")
@Tag(name = "Payment Methods", description = "Global supported payment methods")
public class PaymentMethodController {

    private final PaymentMethodService paymentMethodService;

    public PaymentMethodController(PaymentMethodService paymentMethodService) {
        this.paymentMethodService = paymentMethodService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Create payment method (PLATFORM_ADMIN)")
    public ApiResponse<PaymentMethodResponse> create(@Valid @RequestBody CreatePaymentMethodRequest request) {
        return ApiResponse.created(paymentMethodService.create(request));
    }

    @GetMapping
    @Operation(summary = "List payment methods")
    public ApiResponse<List<PaymentMethodResponse>> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return ApiResponse.ok(paymentMethodService.list(activeOnly));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment method by ID")
    public ApiResponse<PaymentMethodResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(paymentMethodService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Update payment method (PLATFORM_ADMIN)")
    public ApiResponse<PaymentMethodResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePaymentMethodRequest request) {
        return ApiResponse.ok(paymentMethodService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Delete payment method (PLATFORM_ADMIN)")
    public void delete(@PathVariable UUID id) {
        paymentMethodService.delete(id);
    }
}
