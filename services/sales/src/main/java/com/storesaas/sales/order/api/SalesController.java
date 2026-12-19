package com.storesaas.sales.order.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.sales.common.api.SalesDtos.CloseShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.CreateSaleOrderRequest;
import com.storesaas.sales.common.api.SalesDtos.CreateSalesReturnRequest;
import com.storesaas.sales.common.api.SalesDtos.OpenShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.ReceiptDto;
import com.storesaas.sales.common.api.SalesDtos.SaleOrderDto;
import com.storesaas.sales.common.api.SalesDtos.SalesReturnDto;
import com.storesaas.sales.common.api.SalesDtos.ShiftDto;
import com.storesaas.sales.order.application.SalesService;
import com.storesaas.sales.order.domain.SaleOrderStatus;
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
@RequestMapping("/v1/sales")
public class SalesController {

    private final SalesService salesService;

    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    @GetMapping("/shifts")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<ShiftDto>> listShifts(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "openedAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(salesService.listShifts(
                branchId, mineOnly, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/shifts/current")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ShiftDto> currentShift(@RequestParam(required = false) UUID branchId) {
        return ApiResponse.ok(salesService.getCurrentOpenShift(branchId));
    }

    @PostMapping("/shifts/open")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<ShiftDto> openShift(@Valid @RequestBody OpenShiftRequest request) {
        return ApiResponse.ok(salesService.openShift(request));
    }

    @PostMapping("/shifts/{id}/close")
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<ShiftDto> closeShift(@PathVariable UUID id, @Valid @RequestBody CloseShiftRequest request) {
        return ApiResponse.ok(salesService.closeShift(id, request));
    }

    @GetMapping("/orders")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<SaleOrderDto>> listOrders(
            @RequestParam(required = false) SaleOrderStatus status,
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID shiftId,
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) String invoiceNumber,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(salesService.listOrders(
                status, branchId, shiftId, productId, invoiceNumber, mineOnly,
                new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<SaleOrderDto> getOrder(@PathVariable UUID id) {
        return ApiResponse.ok(salesService.getOrder(id));
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<SaleOrderDto> createOrder(@Valid @RequestBody CreateSaleOrderRequest request) {
        return ApiResponse.ok(salesService.createSaleOrder(request));
    }

    @GetMapping("/orders/{id}/receipt")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ReceiptDto> getReceipt(@PathVariable UUID id) {
        return ApiResponse.ok(salesService.getReceiptByOrderId(id));
    }

    @GetMapping("/receipts/by-number/{receiptNumber}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<ReceiptDto> getReceiptByNumber(@PathVariable String receiptNumber) {
        return ApiResponse.ok(salesService.getReceiptByNumber(receiptNumber));
    }

    @GetMapping("/returns")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<SalesReturnDto>> listReturns(
            @RequestParam(required = false) UUID saleOrderId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "confirmedAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(salesService.listReturns(
                saleOrderId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @PostMapping("/returns")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<SalesReturnDto> createReturn(@Valid @RequestBody CreateSalesReturnRequest request) {
        return ApiResponse.ok(salesService.createSalesReturn(request));
    }
}
