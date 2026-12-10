package com.storesaas.partner.supplier.api;

import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.contact.api.ContactDtos.ContactPersonDto;
import com.storesaas.partner.contact.api.ContactDtos.SaveContactPersonRequest;
import com.storesaas.partner.supplier.api.SupplierDtos.SaveSupplierRequest;
import com.storesaas.partner.supplier.api.SupplierDtos.SupplierDto;
import com.storesaas.partner.supplier.application.SupplierService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/v1/partners/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<SupplierDto>> list(
            @RequestParam(required = false) PartnerStatus status,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(supplierService.search(status, query, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<SupplierDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(supplierService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<SupplierDto> create(@Valid @RequestBody SaveSupplierRequest request) {
        return ApiResponse.ok(supplierService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<SupplierDto> update(@PathVariable UUID id, @Valid @RequestBody SaveSupplierRequest request) {
        return ApiResponse.ok(supplierService.update(id, request));
    }

    @GetMapping("/{id}/contacts")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ContactPersonDto>> contacts(@PathVariable UUID id) {
        return ApiResponse.ok(supplierService.listContacts(id));
    }

    @PostMapping("/{id}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<ContactPersonDto> addContact(
            @PathVariable UUID id,
            @Valid @RequestBody SaveContactPersonRequest request) {
        return ApiResponse.ok(supplierService.addContact(id, request));
    }
}
