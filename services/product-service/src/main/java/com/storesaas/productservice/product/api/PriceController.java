package com.storesaas.productservice.product.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.product.api.ProductDtos.CreatePriceRequest;
import com.storesaas.productservice.product.api.ProductDtos.PriceResponse;
import com.storesaas.productservice.product.api.ProductDtos.UpdatePriceRequest;
import com.storesaas.productservice.product.application.PriceService;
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

import java.util.UUID;

/**
 * REST endpoints for variant selling and cost prices in USD/KHR.
 */
@RestController
@RequestMapping("/v1/prices")
@Tag(name = "Prices", description = "Variant pricing endpoints (USD / KHR)")
public class PriceController {

    private final PriceService priceService;

    public PriceController(PriceService priceService) {
        this.priceService = priceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Create price")
    public ApiResponse<PriceResponse> create(@Valid @RequestBody CreatePriceRequest request) {
        return ApiResponse.created(priceService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get price by ID")
    public ApiResponse<PriceResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(priceService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List prices")
    public ApiResponse<PageResponse<PriceResponse>> list(
            @RequestParam(required = false) UUID variantId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(priceService.list(variantId, PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Update price")
    public ApiResponse<PriceResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePriceRequest request) {
        return ApiResponse.ok(priceService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Delete price")
    public void delete(@PathVariable UUID id) {
        priceService.delete(id);
    }
}
