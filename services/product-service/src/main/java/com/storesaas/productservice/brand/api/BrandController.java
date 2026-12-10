package com.storesaas.productservice.brand.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.brand.api.BrandDtos.BrandResponse;
import com.storesaas.productservice.brand.api.BrandDtos.CreateBrandRequest;
import com.storesaas.productservice.brand.api.BrandDtos.UpdateBrandRequest;
import com.storesaas.productservice.brand.application.BrandService;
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
 * REST endpoints for tenant-scoped product brands.
 */
@RestController
@RequestMapping("/v1/brands")
@Tag(name = "Brands", description = "Product brand management endpoints")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Create brand")
    public ApiResponse<BrandResponse> create(@Valid @RequestBody CreateBrandRequest request) {
        return ApiResponse.created(brandService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get brand by ID")
    public ApiResponse<BrandResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(brandService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List brands")
    public ApiResponse<PageResponse<BrandResponse>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(brandService.list(PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Update brand")
    public ApiResponse<BrandResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBrandRequest request) {
        return ApiResponse.ok(brandService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Delete brand")
    public void delete(@PathVariable UUID id) {
        brandService.delete(id);
    }
}
