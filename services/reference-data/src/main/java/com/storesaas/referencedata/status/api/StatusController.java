package com.storesaas.referencedata.status.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.referencedata.status.api.StatusDtos.CreateStatusRequest;
import com.storesaas.referencedata.status.api.StatusDtos.StatusResponse;
import com.storesaas.referencedata.status.api.StatusDtos.UpdateStatusRequest;
import com.storesaas.referencedata.status.application.StatusService;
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
 * REST endpoints for global domain workflow statuses.
 */
@RestController
@RequestMapping("/v1/statuses")
@Tag(name = "Statuses", description = "Global domain workflow statuses")
public class StatusController {

    private final StatusService statusService;

    public StatusController(StatusService statusService) {
        this.statusService = statusService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Create status (PLATFORM_ADMIN)")
    public ApiResponse<StatusResponse> create(@Valid @RequestBody CreateStatusRequest request) {
        return ApiResponse.created(statusService.create(request));
    }

    @GetMapping
    @Operation(summary = "List statuses optionally filtered by domain")
    public ApiResponse<List<StatusResponse>> list(@RequestParam(required = false) String domain) {
        return ApiResponse.ok(statusService.list(domain));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get status by ID")
    public ApiResponse<StatusResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(statusService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Update status (PLATFORM_ADMIN)")
    public ApiResponse<StatusResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequest request) {
        return ApiResponse.ok(statusService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Delete status (PLATFORM_ADMIN)")
    public void delete(@PathVariable UUID id) {
        statusService.delete(id);
    }
}
