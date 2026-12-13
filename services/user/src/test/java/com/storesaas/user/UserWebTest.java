package com.storesaas.user;

import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner;
import com.storesaas.user.user.infrastructure.KeycloakUserProvisioner.KeycloakUserSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "user.keycloak.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class UserWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private KeycloakUserProvisioner keycloakProvisioner;

    @Test
    void exposesHealthAndOpenApiDocsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("User Service API"))
                .andExpect(jsonPath("$.paths['/v1/users']").exists())
                .andExpect(jsonPath("$.paths['/v1/users/me']").exists())
                .andExpect(jsonPath("$.paths['/v1/users/{id}/disable']").exists());
    }

    @Test
    void managesUserLifecycleWithKeycloakProvisioningAndTenantIsolation() throws Exception {
        mockMvc.perform(get("/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-kc-1").claim("business_id", "biz-u-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("kc-staff-1").claim("business_id", "biz-u-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-kc-2").claim("business_id", "biz-u-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        UUID branch1 = UUID.randomUUID();
        UUID branch2 = UUID.randomUUID();

        // Cashier cannot create users
        mockMvc.perform(post("/v1/users")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"denied",
                                  "name":"Denied User",
                                  "email":"denied@store.kh"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        when(keycloakProvisioner.createUser(any())).thenReturn("kc-staff-1");

        MvcResult createResult = mockMvc.perform(post("/v1/users")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"sokha.cashier",
                                  "name":"Sokha Cashier",
                                  "email":"sokha.cashier@store.kh",
                                  "phone":"+85512345678",
                                  "temporaryPassword":"Password123!",
                                  "branchIds":["%s"],
                                  "primaryBranchId":"%s"
                                }
                                """.formatted(branch1, branch1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.keycloakUserId").value("kc-staff-1"))
                .andExpect(jsonPath("$.data.businessId").value("biz-u-web-1"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.branches[0].primaryBranch").value(true))
                .andReturn();

        String userId = extractId(createResult);

        mockMvc.perform(get("/v1/users/me").with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("sokha.cashier"));

        mockMvc.perform(put("/v1/users/{id}", userId)
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Sokha Senior Cashier",
                                  "phone":"+85598765432",
                                  "branchIds":["%s","%s"],
                                  "primaryBranchId":"%s"
                                }
                                """.formatted(branch1, branch2, branch2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Sokha Senior Cashier"))
                .andExpect(jsonPath("$.data.branches.length()").value(2));

        // Cross-tenant isolation: Tenant 2 gets 404 for Tenant 1's user and 409 on duplicate global email
        mockMvc.perform(get("/v1/users/{id}", userId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("USER_NOT_FOUND"));

        mockMvc.perform(post("/v1/users")
                        .with(ownerBiz2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"another.user",
                                  "name":"Another User",
                                  "email":"sokha.cashier@store.kh"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("USER_EMAIL_EXISTS"));

        // Disable & re-enable user
        mockMvc.perform(post("/v1/users/{id}/disable", userId).with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISABLED"));
        verify(keycloakProvisioner).setUserEnabled("kc-staff-1", false);

        mockMvc.perform(post("/v1/users/{id}/enable", userId).with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        verify(keycloakProvisioner).setUserEnabled("kc-staff-1", true);

        // Update role + delete user
        mockMvc.perform(put("/v1/users/{id}", userId)
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Sokha Branch Manager",
                                  "phone":"+85598765432",
                                  "roleCode":"MANAGER"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roleCode").value("MANAGER"));
        verify(keycloakProvisioner).updateUser("kc-staff-1", "Sokha Branch Manager", "MANAGER");

        mockMvc.perform(delete("/v1/users/{id}", userId).with(ownerBiz1))
                .andExpect(status().isNoContent());
        verify(keycloakProvisioner).deleteUser("kc-staff-1");

        mockMvc.perform(get("/v1/users/{id}", userId).with(ownerBiz1))
                .andExpect(status().isNotFound());

        when(keycloakProvisioner.listUsersByBusinessId("biz-u-web-1")).thenReturn(List.of(
                new KeycloakUserSnapshot("kc-owner-1", "owner", "Sokha Owner", "owner@store.kh", true, "OWNER", List.of(branch1)),
                new KeycloakUserSnapshot("kc-cashier-2", "cashier", "Bopha Cashier", "cashier@store.kh", true, "CASHIER", List.of(branch1))
        ));

        mockMvc.perform(post("/v1/users/sync-keycloak").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].roleCode").value("OWNER"))
                .andExpect(jsonPath("$.data[1].roleCode").value("CASHIER"));

        // Re-running sync is idempotent
        mockMvc.perform(post("/v1/users/sync-keycloak").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    private String extractId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asString();
    }
}
