package com.storesaas.accesscontrol;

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

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:access_control_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class AccessControlWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void exposesHealthAndOpenApiDocsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Access Control Service API"))
                .andExpect(jsonPath("$.paths['/v1/access-control/permissions']").exists())
                .andExpect(jsonPath("$.paths['/v1/access-control/roles']").exists())
                .andExpect(jsonPath("$.paths['/v1/access-control/assignments']").exists())
                .andExpect(jsonPath("$.paths['/v1/access-control/me/permissions']").exists());
    }

    @Test
    void enforcesRbacTenantIsolationAndEffectivePermissionsResolution() throws Exception {
        mockMvc.perform(get("/v1/access-control/me/permissions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-ac-1").claim("business_id", "biz-ac-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-ac-1").claim("business_id", "biz-ac-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-ac-2").claim("business_id", "biz-ac-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        mockMvc.perform(get("/v1/access-control/permissions").with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(28));

        // Cashier cannot create custom roles
        mockMvc.perform(post("/v1/access-control/roles")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code":"LEAD_CASHIER",
                                  "name":"Lead Cashier",
                                  "permissionCodes":["sales:write"]
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        // Owner seeds default roles idempotently
        mockMvc.perform(post("/v1/access-control/roles/seed-defaults").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(5));

        // Owner creates a custom role
        MvcResult createRoleResult = mockMvc.perform(post("/v1/access-control/roles")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code":"SHIFT_LEAD",
                                  "name":"Shift Lead",
                                  "description":"Branch shift lead",
                                  "permissionCodes":["sales:read","sales:write","report:read"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("SHIFT_LEAD"))
                .andExpect(jsonPath("$.data.systemRole").value(false))
                .andReturn();

        JsonNode createdRole = objectMapper.readTree(createRoleResult.getResponse().getContentAsString()).get("data");
        UUID customRoleId = UUID.fromString(createdRole.get("id").asString());
        UUID branch1 = UUID.randomUUID();

        // Owner updates custom role permissions
        mockMvc.perform(put("/v1/access-control/roles/{id}", customRoleId)
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Senior Shift Lead",
                                  "description":"Updated",
                                  "permissionCodes":["sales:read","sales:write","payment:read","report:read"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Senior Shift Lead"));

        // Assign custom role to cashier-ac-1
        MvcResult assignResult = mockMvc.perform(post("/v1/access-control/assignments")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId":"cashier-ac-1",
                                  "roleId":"%s",
                                  "branchId":"%s"
                                }
                                """.formatted(customRoleId, branch1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.roleCode").value("SHIFT_LEAD"))
                .andReturn();

        UUID assignmentId = UUID.fromString(
                objectMapper.readTree(assignResult.getResponse().getContentAsString())
                        .get("data").get("id").asString());

        // Cashier queries effective permissions for assigned branch -> gets custom role permissions
        mockMvc.perform(get("/v1/access-control/me/permissions")
                        .with(cashierBiz1)
                        .param("branchId", branch1.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("SHIFT_LEAD"))
                .andExpect(jsonPath("$.data.permissions.length()").value(4));

        // Different branch sees no assignment
        mockMvc.perform(get("/v1/access-control/me/permissions")
                        .with(cashierBiz1)
                        .param("branchId", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles.length()").value(0));

        // Owner of business 2 cannot read business 1's role
        mockMvc.perform(get("/v1/access-control/roles/{id}", customRoleId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_CONTROL_ROLE_NOT_FOUND"));

        // Revoke assignment and confirm effective permissions cleared
        mockMvc.perform(delete("/v1/access-control/assignments/{id}", assignmentId).with(ownerBiz1))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/v1/access-control/me/permissions")
                        .with(cashierBiz1)
                        .param("branchId", branch1.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions.length()").value(0));
    }
}
