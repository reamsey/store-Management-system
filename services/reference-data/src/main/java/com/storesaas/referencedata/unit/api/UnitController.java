package com.storesaas.referencedata.unit.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.referencedata.unit.api.UnitDtos.CreateUnitRequest;
import com.storesaas.referencedata.unit.api.UnitDtos.UnitResponse;
import com.storesaas.referencedata.unit.api.UnitDtos.UpdateUnitRequest;
import com.storesaas.referencedata.unit.application.UnitService;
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
 * REST endpoints for global units of measure.
 */
@RestController
@RequestMapping("/v1/units")
@Tag(name = "Units", description = "Global units of measure with base unit conversion factors")
public class UnitController {

    private final UnitService unitService;

    public UnitController(UnitService unitService) {
        this.unitService = unitService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Create unit (PLATFORM_ADMIN)")
    public ApiResponse<UnitResponse> create(@Valid @RequestBody CreateUnitRequest request) {
        return ApiResponse.created(unitService.create(request));
    }

    @GetMapping
    @Operation(summary = "List units")
    public ApiResponse<List<UnitResponse>> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return ApiResponse.ok(unitService.list(activeOnly));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get unit by ID")
    public ApiResponse<UnitResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(unitService.getById(id));
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get unit by code")
    public ApiResponse<UnitResponse> getByCode(@PathVariable String code) {
        return ApiResponse.ok(unitService.getByCode(code));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Update unit (PLATFORM_ADMIN)")
    public ApiResponse<UnitResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateUnitRequest request) {
        return ApiResponse.ok(unitService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Delete unit (PLATFORM_ADMIN)")
    public void delete(@PathVariable UUID id) {
        unitService.delete(id);
    }
}
