package com.storesaas.partner.customer.api;

import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.contact.api.ContactDtos.ContactPersonDto;
import com.storesaas.partner.contact.api.ContactDtos.SaveContactPersonRequest;
import com.storesaas.partner.customer.api.CustomerDtos.CustomerDto;
import com.storesaas.partner.customer.api.CustomerDtos.QuickCreateCustomerRequest;
import com.storesaas.partner.customer.api.CustomerDtos.SaveCustomerRequest;
import com.storesaas.partner.customer.application.CustomerService;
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
@RequestMapping("/v1/partners/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<CustomerDto>> list(
            @RequestParam(required = false) PartnerStatus status,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(customerService.search(status, query, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(customerService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<CustomerDto> create(@Valid @RequestBody SaveCustomerRequest request) {
        return ApiResponse.ok(customerService.create(request));
    }

    @PostMapping("/quick")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'PLATFORM_ADMIN')")
    public ApiResponse<CustomerDto> quickCreate(@Valid @RequestBody QuickCreateCustomerRequest request) {
        return ApiResponse.ok(customerService.quickCreate(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<CustomerDto> update(@PathVariable UUID id, @Valid @RequestBody SaveCustomerRequest request) {
        return ApiResponse.ok(customerService.update(id, request));
    }

    @GetMapping("/{id}/contacts")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<ContactPersonDto>> contacts(@PathVariable UUID id) {
        return ApiResponse.ok(customerService.listContacts(id));
    }

    @PostMapping("/{id}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    public ApiResponse<ContactPersonDto> addContact(
            @PathVariable UUID id,
            @Valid @RequestBody SaveContactPersonRequest request) {
        return ApiResponse.ok(customerService.addContact(id, request));
    }
}
