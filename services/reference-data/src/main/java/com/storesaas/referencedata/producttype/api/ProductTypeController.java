package com.storesaas.referencedata.producttype.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.CreateProductTypeRequest;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.ProductTypeResponse;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.UpdateProductTypeRequest;
import com.storesaas.referencedata.producttype.application.ProductTypeService;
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
 * REST endpoints for global product types.
 */
@RestController
@RequestMapping("/v1/product-types")
@Tag(name = "Product Types", description = "Global product classification types")
public class ProductTypeController {

    private final ProductTypeService productTypeService;

    public ProductTypeController(ProductTypeService productTypeService) {
        this.productTypeService = productTypeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Create product type (PLATFORM_ADMIN)")
    public ApiResponse<ProductTypeResponse> create(@Valid @RequestBody CreateProductTypeRequest request) {
        return ApiResponse.created(productTypeService.create(request));
    }

    @GetMapping
    @Operation(summary = "List product types")
    public ApiResponse<List<ProductTypeResponse>> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return ApiResponse.ok(productTypeService.list(activeOnly));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product type by ID")
    public ApiResponse<ProductTypeResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(productTypeService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Update product type (PLATFORM_ADMIN)")
    public ApiResponse<ProductTypeResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductTypeRequest request) {
        return ApiResponse.ok(productTypeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Delete product type (PLATFORM_ADMIN)")
    public void delete(@PathVariable UUID id) {
        productTypeService.delete(id);
    }
}
