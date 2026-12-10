package com.storesaas.inventory.stock.api;

import com.storesaas.inventory.common.api.InventoryDtos.CreateAdjustmentRequest;
import com.storesaas.inventory.common.api.InventoryDtos.CreateLocationRequest;
import com.storesaas.inventory.common.api.InventoryDtos.CreateStockCountRequest;
import com.storesaas.inventory.common.api.InventoryDtos.CreateTransferRequest;
import com.storesaas.inventory.common.api.InventoryDtos.StockAdjustmentDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockBalanceDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockCountDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockMovementDto;
import com.storesaas.inventory.common.api.InventoryDtos.StockTransferDto;
import com.storesaas.inventory.common.api.InventoryDtos.WarehouseLocationDto;
import com.storesaas.inventory.stock.application.InventoryService;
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
@RequestMapping("/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/locations")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<WarehouseLocationDto>> listLocations(
            @RequestParam(required = false) UUID branchId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(inventoryService.listLocations(branchId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @PostMapping("/locations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<WarehouseLocationDto> createLocation(@Valid @RequestBody CreateLocationRequest request) {
        return ApiResponse.ok(inventoryService.createLocation(request));
    }

    @GetMapping("/balances")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<StockBalanceDto>> listBalances(
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) UUID productId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(inventoryService.listBalances(locationId, productId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/movements")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<StockMovementDto>> listMovements(
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) UUID productId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(inventoryService.listMovements(locationId, productId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @PostMapping("/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<StockAdjustmentDto> adjust(@Valid @RequestBody CreateAdjustmentRequest request) {
        return ApiResponse.ok(inventoryService.adjustStock(request));
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<StockTransferDto> transfer(@Valid @RequestBody CreateTransferRequest request) {
        return ApiResponse.ok(inventoryService.transferStock(request));
    }

    @PostMapping("/counts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<StockCountDto> createCount(@Valid @RequestBody CreateStockCountRequest request) {
        return ApiResponse.ok(inventoryService.createStockCount(request));
    }

    @PostMapping("/counts/{id}/approve")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<StockCountDto> approveCount(@PathVariable UUID id) {
        return ApiResponse.ok(inventoryService.approveStockCount(id));
    }
}
