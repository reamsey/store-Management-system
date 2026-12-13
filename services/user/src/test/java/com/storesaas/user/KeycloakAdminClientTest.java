package com.storesaas.user;

import com.storesaas.user.user.infrastructure.KeycloakAdminClient;
import com.storesaas.user.user.infrastructure.KeycloakProperties;
import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner.CreateKeycloakUserCommand;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class KeycloakAdminClientTest {

    @Test
    void createsUserWithTenantClaimsAndTogglesEnabledState() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        KeycloakProperties props = new KeycloakProperties();
        props.setServerUrl("http://keycloak.local:8180");
        props.setRealm("store-saas");
        props.setAdminRealm("master");
        props.setClientId("admin-cli");
        props.setUsername("admin");
        props.setPassword("admin");

        KeycloakAdminClient client = new KeycloakAdminClient(builder, props);
        UUID branchId = UUID.randomUUID();

        server.expect(requestTo("http://keycloak.local:8180/realms/master/protocol/openid-connect/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"kc-admin-jwt\"}", MediaType.APPLICATION_JSON));

        HttpHeaders locationHeaders = new HttpHeaders();
        locationHeaders.setLocation(URI.create("http://keycloak.local:8180/admin/realms/store-saas/users/kc-user-99"));
        server.expect(requestTo("http://keycloak.local:8180/admin/realms/store-saas/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer kc-admin-jwt"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"business_id\":[\"biz-kc-1\"]")))
                .andRespond(withStatus(HttpStatus.CREATED).headers(locationHeaders));

        String createdId = client.createUser(new CreateKeycloakUserCommand(
                "biz-kc-1",
                "dara.cashier",
                "Dara Cashier",
                "dara@store.kh",
                "TempPass123!",
                List.of(branchId)));
        assertThat(createdId).isEqualTo("kc-user-99");
        server.verify();
        server.reset();

        server.expect(requestTo("http://keycloak.local:8180/realms/master/protocol/openid-connect/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"kc-admin-jwt-2\"}", MediaType.APPLICATION_JSON));

        server.expect(requestTo("http://keycloak.local:8180/admin/realms/store-saas/users/kc-user-99"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer kc-admin-jwt-2"))
                .andExpect(content().json("{\"enabled\":false}"))
                .andRespond(withNoContent());

        client.setUserEnabled("kc-user-99", false);
        server.verify();
        server.reset();

        server.expect(requestTo("http://keycloak.local:8180/realms/master/protocol/openid-connect/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"kc-admin-jwt-3\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://keycloak.local:8180/admin/realms/store-saas/users?max=200"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "id":"kc-owner-1",
                            "username":"owner",
                            "email":"owner@storesaas.local",
                            "firstName":"Sokha",
                            "lastName":"Owner",
                            "enabled":true,
                            "attributes":{"business_id":["biz-kc-1"]}
                          },
                          {
                            "id":"kc-other",
                            "username":"other",
                            "email":"other@storesaas.local",
                            "attributes":{"business_id":["biz-other"]}
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://keycloak.local:8180/admin/realms/store-saas/users/kc-owner-1/role-mappings/realm"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[{\"name\":\"OWNER\"}]", MediaType.APPLICATION_JSON));

        var synced = client.listUsersByBusinessId("biz-kc-1");
        assertThat(synced).hasSize(1);
        assertThat(synced.getFirst().username()).isEqualTo("owner");
        assertThat(synced.getFirst().roleCode()).isEqualTo("OWNER");
        server.verify();
    }
}
