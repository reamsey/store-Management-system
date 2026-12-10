package com.storesaas.productservice.product.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.product.api.ProductDtos.BarcodeLookupResponse;
import com.storesaas.productservice.product.api.ProductDtos.BarcodeResponse;
import com.storesaas.productservice.product.api.ProductDtos.CreateBarcodeRequest;
import com.storesaas.productservice.product.api.ProductDtos.UpdateBarcodeRequest;
import com.storesaas.productservice.product.application.BarcodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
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
 * REST endpoints for variant barcodes and POS barcode lookup.
 */
@Validated
@RestController
@RequestMapping("/v1/barcodes")
@Tag(name = "Barcodes", description = "Barcode management and POS scan lookup endpoints")
public class BarcodeController {

    private final BarcodeService barcodeService;

    public BarcodeController(BarcodeService barcodeService) {
        this.barcodeService = barcodeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER')")
    @Operation(summary = "Create barcode")
    public ApiResponse<BarcodeResponse> create(@Valid @RequestBody CreateBarcodeRequest request) {
        return ApiResponse.created(barcodeService.create(request));
    }

    @GetMapping("/lookup")
    @Operation(summary = "Lookup product, variant, and prices by scanned barcode")
    public ApiResponse<BarcodeLookupResponse> lookup(@RequestParam @NotBlank String code) {
        return ApiResponse.ok(barcodeService.lookupByCode(code));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get barcode by ID")
    public ApiResponse<BarcodeResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(barcodeService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List barcodes")
    public ApiResponse<PageResponse<BarcodeResponse>> list(
            @RequestParam(required = false) UUID variantId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(barcodeService.list(variantId, PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER')")
    @Operation(summary = "Update barcode")
    public ApiResponse<BarcodeResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBarcodeRequest request) {
        return ApiResponse.ok(barcodeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER')")
    @Operation(summary = "Delete barcode")
    public void delete(@PathVariable UUID id) {
        barcodeService.delete(id);
    }
}
