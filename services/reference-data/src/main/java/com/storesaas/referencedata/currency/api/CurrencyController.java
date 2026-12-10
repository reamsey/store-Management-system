package com.storesaas.referencedata.currency.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.referencedata.currency.api.CurrencyDtos.CreateCurrencyRequest;
import com.storesaas.referencedata.currency.api.CurrencyDtos.CurrencyResponse;
import com.storesaas.referencedata.currency.api.CurrencyDtos.UpdateCurrencyRequest;
import com.storesaas.referencedata.currency.application.CurrencyService;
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
 * REST endpoints for global currencies.
 */
@RestController
@RequestMapping("/v1/currencies")
@Tag(name = "Currencies", description = "Global supported currencies (USD, KHR)")
public class CurrencyController {

    private final CurrencyService currencyService;

    public CurrencyController(CurrencyService currencyService) {
        this.currencyService = currencyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Create currency (PLATFORM_ADMIN)")
    public ApiResponse<CurrencyResponse> create(@Valid @RequestBody CreateCurrencyRequest request) {
        return ApiResponse.created(currencyService.create(request));
    }

    @GetMapping
    @Operation(summary = "List currencies")
    public ApiResponse<List<CurrencyResponse>> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return ApiResponse.ok(currencyService.list(activeOnly));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get currency by ID")
    public ApiResponse<CurrencyResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(currencyService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Update currency (PLATFORM_ADMIN)")
    public ApiResponse<CurrencyResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCurrencyRequest request) {
        return ApiResponse.ok(currencyService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Delete currency (PLATFORM_ADMIN)")
    public void delete(@PathVariable UUID id) {
        currencyService.delete(id);
    }
}
