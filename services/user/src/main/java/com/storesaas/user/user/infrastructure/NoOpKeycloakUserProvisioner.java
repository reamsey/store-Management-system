package com.storesaas.user.user.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Fallback provisioner used when {@code user.keycloak.enabled=false} (such as offline integration tests).
 */
@Component
@ConditionalOnProperty(name = "user.keycloak.enabled", havingValue = "false")
public class NoOpKeycloakUserProvisioner implements KeycloakUserProvisioner {

    private static final Logger log = LoggerFactory.getLogger(NoOpKeycloakUserProvisioner.class);

    @Override
    public String createUser(CreateKeycloakUserCommand command) {
        String id = UUID.randomUUID().toString();
        log.debug("Keycloak disabled; generated local keycloakUserId={} for username={}", id, command.username());
        return id;
    }

    @Override
    public void updateUser(String keycloakUserId, String name, String roleCode) {
        log.debug("Keycloak disabled; ignoring updateUser({}, {}, {})", keycloakUserId, name, roleCode);
    }

    @Override
    public void setUserEnabled(String keycloakUserId, boolean enabled) {
        log.debug("Keycloak disabled; ignoring setUserEnabled({}, {})", keycloakUserId, enabled);
    }

    @Override
    public void deleteUser(String keycloakUserId) {
        log.debug("Keycloak disabled; ignoring deleteUser({})", keycloakUserId);
    }

    @Override
    public List<KeycloakUserSnapshot> listUsersByBusinessId(String businessId) {
        return List.of();
    }
}
