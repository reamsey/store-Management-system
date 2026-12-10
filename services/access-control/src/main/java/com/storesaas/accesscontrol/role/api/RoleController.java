package com.storesaas.accesscontrol.role.api;

import com.storesaas.accesscontrol.role.api.RoleDtos.CreateRoleRequest;
import com.storesaas.accesscontrol.role.api.RoleDtos.RoleDto;
import com.storesaas.accesscontrol.role.api.RoleDtos.UpdateRoleRequest;
import com.storesaas.accesscontrol.role.application.RoleService;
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
@RequestMapping("/v1/access-control/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<PageResponse<RoleDto>> list(
            @RequestParam(required = false) Boolean active,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        PageRequestParams params = new PageRequestParams(page, size, sortBy, direction);
        return ApiResponse.ok(roleService.listRoles(active, query, params));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<RoleDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(roleService.getRole(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<RoleDto> create(@Valid @RequestBody CreateRoleRequest request) {
        return ApiResponse.ok(roleService.createCustomRole(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<RoleDto> update(@PathVariable UUID id, @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.ok(roleService.updateRole(id, request));
    }

    @PostMapping("/seed-defaults")
    @PreAuthorize("hasAnyRole('OWNER', 'PLATFORM_ADMIN')")
    public ApiResponse<List<RoleDto>> seedDefaults() {
        return ApiResponse.ok(roleService.seedDefaultRolesForCurrentTenant());
    }
}
