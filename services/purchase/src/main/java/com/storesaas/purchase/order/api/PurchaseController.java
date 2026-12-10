package com.storesaas.purchase.order.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.purchase.common.api.PurchaseDtos.CreateGoodsReceiptRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.CreatePurchaseOrderRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.CreatePurchaseReturnRequest;
import com.storesaas.purchase.common.api.PurchaseDtos.GoodsReceiptDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseOrderDto;
import com.storesaas.purchase.common.api.PurchaseDtos.PurchaseReturnDto;
import com.storesaas.purchase.order.application.PurchaseService;
import com.storesaas.purchase.order.domain.PurchaseOrderStatus;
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
@RequestMapping("/v1/purchases")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping("/orders")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<PurchaseOrderDto>> listOrders(
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(purchaseService.listOrders(status, supplierId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PurchaseOrderDto> getOrder(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.getOrder(id));
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<PurchaseOrderDto> createOrder(@Valid @RequestBody CreatePurchaseOrderRequest request) {
        return ApiResponse.ok(purchaseService.createOrder(request));
    }

    @PostMapping("/orders/{id}/approve")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<PurchaseOrderDto> approveOrder(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.approveOrder(id));
    }

    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<PurchaseOrderDto> cancelOrder(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.cancelOrder(id));
    }

    @GetMapping("/receipts")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<GoodsReceiptDto>> listReceipts(
            @RequestParam(required = false) UUID purchaseOrderId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(purchaseService.listReceipts(purchaseOrderId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @PostMapping("/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<GoodsReceiptDto> createReceipt(@Valid @RequestBody CreateGoodsReceiptRequest request) {
        return ApiResponse.ok(purchaseService.createReceipt(request));
    }

    @PostMapping("/receipts/{id}/confirm")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<GoodsReceiptDto> confirmReceipt(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.confirmReceipt(id));
    }

    @GetMapping("/returns")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<PurchaseReturnDto>> listReturns(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(purchaseService.listReturns(new PageRequestParams(page, size, sortBy, direction)));
    }

    @PostMapping("/returns")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<PurchaseReturnDto> createReturn(@Valid @RequestBody CreatePurchaseReturnRequest request) {
        return ApiResponse.ok(purchaseService.createReturn(request));
    }

    @PostMapping("/returns/{id}/confirm")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<PurchaseReturnDto> confirmReturn(@PathVariable UUID id) {
        return ApiResponse.ok(purchaseService.confirmReturn(id));
    }
}
