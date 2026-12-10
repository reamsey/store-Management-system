package com.storesaas.platform.security;

import java.util.List;
import java.util.Set;

/**
 * Authenticated user projection extracted from Keycloak JWT claims.
 */
public record CurrentUser(
        String userId,
        String businessId,
        List<String> branchIds,
        Set<String> roles,
        String username,
        String email) {

    public CurrentUser {
        branchIds = branchIds == null ? List.of() : List.copyOf(branchIds);
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public boolean hasRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        String normalized = role.startsWith("ROLE_") ? role.substring(5) : role;
        return roles.stream().anyMatch(r -> r.equalsIgnoreCase(normalized));
    }

    public boolean hasBranchAccess(String branchId) {
        return branchId != null && branchIds.contains(branchId);
    }
}
