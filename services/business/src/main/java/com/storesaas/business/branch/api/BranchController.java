package com.storesaas.business.branch.api;

import com.storesaas.business.branch.api.BranchDtos.BranchResponse;
import com.storesaas.business.branch.api.BranchDtos.CreateBranchRequest;
import com.storesaas.business.branch.api.BranchDtos.UpdateBranchRequest;
import com.storesaas.business.branch.application.BranchService;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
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
 * REST endpoints for tenant-scoped store branches.
 */
@RestController
@RequestMapping("/v1/branches")
@Tag(name = "Branches", description = "Tenant-scoped store branch management")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Create branch")
    public ApiResponse<BranchResponse> create(@Valid @RequestBody CreateBranchRequest request) {
        return ApiResponse.created(branchService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get branch by ID")
    public ApiResponse<BranchResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(branchService.getById(id));
    }

    @GetMapping
    @Operation(summary = "List branches")
    public ApiResponse<PageResponse<BranchResponse>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(branchService.list(PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Update branch")
    public ApiResponse<BranchResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBranchRequest request) {
        return ApiResponse.ok(branchService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
    @Operation(summary = "Delete branch")
    public void delete(@PathVariable UUID id) {
        branchService.delete(id);
    }
}
