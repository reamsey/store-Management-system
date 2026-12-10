package com.storesaas.accesscontrol.permission.api;

import com.storesaas.accesscontrol.permission.api.PermissionDtos.PermissionDto;
import com.storesaas.accesscontrol.permission.application.PermissionCatalog;
import com.storesaas.platform.web.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/access-control/permissions")
public class PermissionController {

    private final PermissionCatalog permissionCatalog;

    public PermissionController(PermissionCatalog permissionCatalog) {
        this.permissionCatalog = permissionCatalog;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<PermissionDto>> list() {
        List<PermissionDto> items = permissionCatalog.ensureAllSeeded().stream()
                .map(p -> new PermissionDto(p.getId(), p.getCode(), p.getResource(), p.getAction(), p.getDescription()))
                .toList();
        return ApiResponse.ok(items);
    }
}
