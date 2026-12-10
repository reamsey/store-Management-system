package com.storesaas.user.user.infrastructure;

import java.util.List;
import java.util.UUID;

/**
 * Abstraction for provisioning and toggling user accounts in Keycloak.
 */
public interface KeycloakUserProvisioner {

    String createUser(CreateKeycloakUserCommand command);

    void setUserEnabled(String keycloakUserId, boolean enabled);

    record CreateKeycloakUserCommand(
            String businessId,
            String username,
            String name,
            String email,
            String temporaryPassword,
            List<UUID> branchIds) {
    }
}
