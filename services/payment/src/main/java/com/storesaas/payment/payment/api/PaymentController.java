package com.storesaas.payment.payment.api;

import com.storesaas.payment.payment.api.PaymentDtos.ConfirmPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreatePaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreateRefundRequest;
import com.storesaas.payment.payment.api.PaymentDtos.CreateSupplierPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.FailPaymentRequest;
import com.storesaas.payment.payment.api.PaymentDtos.PaymentDto;
import com.storesaas.payment.payment.api.PaymentDtos.RefundDto;
import com.storesaas.payment.payment.api.PaymentDtos.SupplierPaymentDto;
import com.storesaas.payment.payment.application.PaymentService;
import com.storesaas.payment.payment.domain.PaymentMethod;
import com.storesaas.payment.payment.domain.PaymentStatus;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<PaymentDto>> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) PaymentMethod method,
            @RequestParam(required = false) UUID referenceId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(paymentService.list(
                status, method, referenceId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PaymentDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(paymentService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<PaymentDto> create(@Valid @RequestBody CreatePaymentRequest request) {
        return ApiResponse.ok(paymentService.createPayment(request));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<PaymentDto> confirm(
            @PathVariable UUID id,
            @RequestBody(required = false) ConfirmPaymentRequest request) {
        return ApiResponse.ok(paymentService.confirmPayment(id, request));
    }

    @PostMapping("/{id}/fail")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<PaymentDto> fail(@PathVariable UUID id, @Valid @RequestBody FailPaymentRequest request) {
        return ApiResponse.ok(paymentService.failPayment(id, request));
    }

    @PostMapping("/{id}/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<RefundDto> refund(@PathVariable UUID id, @Valid @RequestBody CreateRefundRequest request) {
        return ApiResponse.ok(paymentService.createRefund(id, request));
    }

    @GetMapping("/supplier-payments")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<PageResponse<SupplierPaymentDto>> listSupplierPayments(
            @RequestParam(required = false) UUID purchaseOrderId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(paymentService.listSupplierPayments(
                purchaseOrderId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @PostMapping("/supplier-payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<SupplierPaymentDto> createSupplierPayment(
            @Valid @RequestBody CreateSupplierPaymentRequest request) {
        return ApiResponse.ok(paymentService.recordSupplierPayment(request));
    }
}
