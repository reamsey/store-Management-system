package com.storesaas.accesscontrol.assignment.api;

import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.AssignRoleRequest;
import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.AssignmentDto;
import com.storesaas.accesscontrol.assignment.api.AssignmentDtos.EffectivePermissionsDto;
import com.storesaas.accesscontrol.assignment.application.AssignmentService;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/v1/access-control")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<PageResponse<AssignmentDto>> list(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        PageRequestParams params = new PageRequestParams(page, size, sortBy, direction);
        return ApiResponse.ok(assignmentService.listAssignments(userId, active, params));
    }

    @PostMapping("/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<AssignmentDto> assign(@Valid @RequestBody AssignRoleRequest request) {
        return ApiResponse.ok(assignmentService.assignRole(request));
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public void revoke(@PathVariable UUID id) {
        assignmentService.revokeAssignment(id);
    }

    @GetMapping("/me/permissions")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<EffectivePermissionsDto> myEffectivePermissions(
            @RequestParam(required = false) UUID branchId) {
        return ApiResponse.ok(assignmentService.getEffectivePermissionsForCurrentUser(branchId));
    }
}
