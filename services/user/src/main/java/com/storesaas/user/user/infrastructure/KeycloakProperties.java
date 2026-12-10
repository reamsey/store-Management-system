package com.storesaas.user.user.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Keycloak Admin REST API connection settings.
 */
@ConfigurationProperties(prefix = "user.keycloak")
public class KeycloakProperties {

    private boolean enabled = true;
    private String serverUrl = "http://localhost:8180";
    private String realm = "store-saas";
    private String adminRealm = "master";
    private String clientId = "admin-cli";
    private String username = "admin";
    private String password = "admin";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public String getRealm() {
        return realm;
    }

    public void setRealm(String realm) {
        this.realm = realm;
    }

    public String getAdminRealm() {
        return adminRealm;
    }

    public void setAdminRealm(String adminRealm) {
        this.adminRealm = adminRealm;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
