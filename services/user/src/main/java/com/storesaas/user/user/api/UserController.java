package com.storesaas.user.user.api;

import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.user.user.api.UserDtos.CreateUserRequest;
import com.storesaas.user.user.api.UserDtos.UpdateUserRequest;
import com.storesaas.user.user.api.UserDtos.UserResponse;
import com.storesaas.user.user.application.UserService;
import com.storesaas.user.user.domain.UserStatus;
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
 * REST endpoints for tenant-scoped user profiles and Keycloak account lifecycle.
 */
@RestController
@RequestMapping("/v1/users")
@Tag(name = "Users", description = "User profile, branch assignment, and Keycloak lifecycle endpoints")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Create user and provision Keycloak account")
    public ApiResponse<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.created(userService.create(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user's profile")
    public ApiResponse<UserResponse> me() {
        return ApiResponse.ok(userService.getCurrentUserProfile());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user profile by ID")
    public ApiResponse<UserResponse> getById(@PathVariable UUID id) {
        return ApiResponse.ok(userService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Search users in current business")
    public ApiResponse<PageResponse<UserResponse>> search(
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(userService.search(
                status,
                query,
                PageRequestParams.of(page, size, sortBy, direction)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Update user profile and branch assignments")
    public ApiResponse<UserResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.ok(userService.update(id, request));
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Disable user in Keycloak and profile store")
    public ApiResponse<UserResponse> disable(@PathVariable UUID id) {
        return ApiResponse.ok(userService.disable(id));
    }

    @PostMapping("/{id}/enable")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Enable user in Keycloak and profile store")
    public ApiResponse<UserResponse> enable(@PathVariable UUID id) {
        return ApiResponse.ok(userService.enable(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Delete user profile and remove Keycloak account")
    public void delete(@PathVariable UUID id) {
        userService.delete(id);
    }

    @PostMapping("/sync-keycloak")
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    @Operation(summary = "Import existing Keycloak realm users for the current business into user profiles")
    public ApiResponse<List<UserResponse>> syncKeycloak() {
        return ApiResponse.ok(userService.syncFromKeycloak());
    }
}
