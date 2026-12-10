package com.storesaas.referencedata.exchangerate.api;

import com.storesaas.platform.validation.ValidCurrency;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.CreateExchangeRateRequest;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.ExchangeRateResponse;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.UpdateExchangeRateRequest;
import com.storesaas.referencedata.exchangerate.application.ExchangeRateService;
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

import java.time.LocalDate;
import java.util.UUID;

/**
 * REST endpoints for tenant-scoped currency exchange rates.
 */
@Validated
@RestController
@RequestMapping("/v1/exchange-rates")
@Tag(name = "Exchange Rates", description = "Business-scoped currency exchange rates")
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    public ExchangeRateController(ExchangeRateService exchangeRateService) {
        this.exchangeRateService = exchangeRateService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    @Operation(summary = "Create business exchange rate")
    public ApiResponse<ExchangeRateResponse> create(@Valid @RequestBody CreateExchangeRateRequest request) {
        return ApiResponse.created(exchangeRateService.create(request));
    }

    @GetMapping("/latest")
    @Operation(summary = "Get latest active exchange rate for a currency pair")
    public ApiResponse<ExchangeRateResponse> latest(
            @RequestParam @NotBlank @ValidCurrency String fromCurrency,
            @RequestParam @NotBlank @ValidCurrency String toCurrency,
            @RequestParam(required = false) LocalDate asOfDate) {
        return ApiResponse.ok(exchangeRateService.getLatest(fromCurrency, toCurrency, asOfDate));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get exchange rate by ID")
    public ApiResponse<ExchangeRateResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(exchangeRateService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List business exchange rates")
    public ApiResponse<PageResponse<ExchangeRateResponse>> list(
            @RequestParam(required = false) String fromCurrency,
            @RequestParam(required = false) String toCurrency,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(exchangeRateService.list(
                fromCurrency,
                toCurrency,
                PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    @Operation(summary = "Update business exchange rate")
    public ApiResponse<ExchangeRateResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateExchangeRateRequest request) {
        return ApiResponse.ok(exchangeRateService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'ACCOUNTANT', 'PLATFORM_ADMIN')")
    @Operation(summary = "Delete business exchange rate")
    public void delete(@PathVariable UUID id) {
        exchangeRateService.delete(id);
    }
}
