package com.storesaas.user.user.infrastructure;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.user.common.domain.UserErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keycloak Admin REST API client creating, updating, role-syncing, disabling, and deleting realm users.
 */
@Component
@EnableConfigurationProperties(KeycloakProperties.class)
@ConditionalOnProperty(name = "user.keycloak.enabled", havingValue = "true", matchIfMissing = true)
public class KeycloakAdminClient implements KeycloakUserProvisioner {

    private static final Set<String> MANAGED_REALM_ROLES = Set.of(
            "OWNER", "MANAGER", "CASHIER", "STOCK_KEEPER", "ACCOUNTANT");

    private final RestClient restClient;
    private final KeycloakProperties properties;

    public KeycloakAdminClient(RestClient.Builder restClientBuilder, KeycloakProperties properties) {
        this.properties = properties;
        this.restClient = restClientBuilder.baseUrl(properties.getServerUrl()).build();
    }

    @Override
    public String createUser(CreateKeycloakUserCommand command) {
        try {
            String adminToken = fetchAdminToken();

            Map<String, Object> attributes = new LinkedHashMap<>();
            attributes.put("business_id", List.of(command.businessId()));
            if (command.branchIds() != null && !command.branchIds().isEmpty()) {
                attributes.put("branch_ids", command.branchIds().stream().map(UUID::toString).toList());
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("username", command.username());
            payload.put("email", command.email());
            payload.put("firstName", command.name());
            payload.put("enabled", true);
            payload.put("emailVerified", true);
            payload.put("attributes", attributes);
            if (command.temporaryPassword() != null && !command.temporaryPassword().isBlank()) {
                payload.put("credentials", List.of(Map.of(
                        "type", "password",
                        "value", command.temporaryPassword(),
                        "temporary", false)));
            }

            ResponseEntity<Void> response = restClient.post()
                    .uri("/admin/realms/{realm}/users", properties.getRealm())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            URI location = response.getHeaders().getLocation();
            if (location == null || location.getPath() == null) {
                throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                        "Keycloak did not return user Location header");
            }
            String path = location.getPath();
            int lastSlash = path.lastIndexOf('/');
            if (lastSlash < 0 || lastSlash == path.length() - 1) {
                throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                        "Invalid Keycloak user Location header: " + path);
            }
            String keycloakUserId = path.substring(lastSlash + 1);
            if (command.roleCode() != null && !command.roleCode().isBlank()) {
                syncRealmRole(adminToken, keycloakUserId, command.roleCode());
            }
            return keycloakUserId;
        } catch (RestClientException ex) {
            throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                    "Failed to create Keycloak user: " + ex.getMessage());
        }
    }

    @Override
    public void updateUser(String keycloakUserId, String name, String roleCode) {
        try {
            String adminToken = fetchAdminToken();
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{id}", properties.getRealm(), keycloakUserId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("firstName", name))
                    .retrieve()
                    .toBodilessEntity();

            if (roleCode != null && !roleCode.isBlank()) {
                syncRealmRole(adminToken, keycloakUserId, roleCode);
            }
        } catch (RestClientException ex) {
            throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                    "Failed to update Keycloak user: " + ex.getMessage());
        }
    }

    @Override
    public void setUserEnabled(String keycloakUserId, boolean enabled) {
        try {
            String adminToken = fetchAdminToken();
            restClient.put()
                    .uri("/admin/realms/{realm}/users/{id}", properties.getRealm(), keycloakUserId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("enabled", enabled))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                    "Failed to update Keycloak user status: " + ex.getMessage());
        }
    }

    @Override
    public void deleteUser(String keycloakUserId) {
        try {
            String adminToken = fetchAdminToken();
            restClient.delete()
                    .uri("/admin/realms/{realm}/users/{id}", properties.getRealm(), keycloakUserId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ignored) {
            // Already deleted in Keycloak
        } catch (RestClientException ex) {
            throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                    "Failed to delete Keycloak user: " + ex.getMessage());
        }
    }

    private void syncRealmRole(String adminToken, String keycloakUserId, String roleCode) {
        String normalized = roleCode.trim().toUpperCase();
        List<Map<String, Object>> currentRoles = restClient.get()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.getRealm(), keycloakUserId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        if (currentRoles != null) {
            List<Map<String, Object>> toRemove = currentRoles.stream()
                    .filter(r -> r.get("name") != null && MANAGED_REALM_ROLES.contains(r.get("name").toString()))
                    .toList();
            if (!toRemove.isEmpty()) {
                restClient.method(HttpMethod.DELETE)
                        .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.getRealm(), keycloakUserId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(toRemove)
                        .retrieve()
                        .toBodilessEntity();
            }
        }

        try {
            Map<String, Object> roleRep = restClient.get()
                    .uri("/admin/realms/{realm}/roles/{role}", properties.getRealm(), normalized)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (roleRep != null) {
                restClient.post()
                        .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.getRealm(), keycloakUserId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(List.of(roleRep))
                        .retrieve()
                        .toBodilessEntity();
            }
        } catch (HttpClientErrorException.NotFound ignored) {
            // Custom business roles managed in access-control may not exist as Keycloak realm roles
        }
    }

    private String fetchAdminToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", properties.getClientId());
        form.add("username", properties.getUsername());
        form.add("password", properties.getPassword());

        TokenResponse tokenResponse = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", properties.getAdminRealm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);

        if (tokenResponse == null || tokenResponse.access_token() == null || tokenResponse.access_token().isBlank()) {
            throw new BusinessException(UserErrorCode.KEYCLOAK_PROVISIONING_FAILED,
                    "Empty access token returned by Keycloak");
        }
        return tokenResponse.access_token();
    }

    record TokenResponse(String access_token) {
    }
}
