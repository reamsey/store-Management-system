package com.storesaas.productservice.product.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.product.api.ProductDtos.CreateVariantRequest;
import com.storesaas.productservice.product.api.ProductDtos.UpdateVariantRequest;
import com.storesaas.productservice.product.api.ProductDtos.VariantResponse;
import com.storesaas.productservice.product.application.VariantService;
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
 * REST endpoints for product variants / SKUs.
 */
@RestController
@RequestMapping("/v1/variants")
@Tag(name = "Variants", description = "Product variant / SKU management endpoints")
public class VariantController {

    private final VariantService variantService;

    public VariantController(VariantService variantService) {
        this.variantService = variantService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Create variant")
    public ApiResponse<VariantResponse> create(@Valid @RequestBody CreateVariantRequest request) {
        return ApiResponse.created(variantService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get variant by ID")
    public ApiResponse<VariantResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(variantService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List variants")
    public ApiResponse<PageResponse<VariantResponse>> list(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(variantService.list(productId, PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Update variant")
    public ApiResponse<VariantResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVariantRequest request) {
        return ApiResponse.ok(variantService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Delete variant")
    public void delete(@PathVariable UUID id) {
        variantService.delete(id);
    }
}
