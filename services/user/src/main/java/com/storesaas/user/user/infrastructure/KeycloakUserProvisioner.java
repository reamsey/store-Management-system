package com.storesaas.user.user.infrastructure;

import java.util.List;
import java.util.UUID;

/**
 * Abstraction for provisioning, updating, toggling, and deleting user accounts in Keycloak.
 */
public interface KeycloakUserProvisioner {

    String createUser(CreateKeycloakUserCommand command);

    void updateUser(String keycloakUserId, String name, String roleCode);

    void setUserEnabled(String keycloakUserId, boolean enabled);

    void deleteUser(String keycloakUserId);

    record CreateKeycloakUserCommand(
            String businessId,
            String username,
            String name,
            String email,
            String temporaryPassword,
            List<UUID> branchIds,
            String roleCode) {

        public CreateKeycloakUserCommand(
                String businessId,
                String username,
                String name,
                String email,
                String temporaryPassword,
                List<UUID> branchIds) {
            this(businessId, username, name, email, temporaryPassword, branchIds, null);
        }
    }
}
