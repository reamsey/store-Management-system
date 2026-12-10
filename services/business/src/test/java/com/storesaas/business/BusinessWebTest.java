package com.storesaas.business;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:business_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class BusinessWebTest {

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
                .andExpect(jsonPath("$.info.title").value("Business Service API"))
                .andExpect(jsonPath("$.paths['/public/v1/businesses/register']").exists())
                .andExpect(jsonPath("$.paths['/v1/businesses/current']").exists())
                .andExpect(jsonPath("$.paths['/v1/branches']").exists())
                .andExpect(jsonPath("$.paths['/v1/business-settings']").exists())
                .andExpect(jsonPath("$.paths['/v1/admin/businesses']").exists());
    }

    @Test
    void registersPublicBusinessAndManagesTenantAndAdminLifecycle() throws Exception {
        mockMvc.perform(get("/v1/businesses/current"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        MvcResult regResult = mockMvc.perform(post("/public/v1/businesses/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "businessName":"Angkor Mini Mart",
                                  "taxId":"K001-998877",
                                  "defaultCurrency":"USD",
                                  "ownerName":"Sokha Owner",
                                  "ownerEmail":"sokha@angkormart.kh",
                                  "phone":"+85512345678",
                                  "initialBranchName":"Phnom Penh HQ",
                                  "initialBranchCode":"HQ",
                                  "initialBranchAddress":"Street 271, Phnom Penh"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.business.status").value("TRIAL"))
                .andExpect(jsonPath("$.data.defaultBranch.code").value("HQ"))
                .andExpect(jsonPath("$.data.defaultBranch.headquarters").value(true))
                .andExpect(jsonPath("$.data.settings.lowStockDefaultThreshold").value(10))
                .andReturn();

        JsonNode regData = objectMapper.readTree(regResult.getResponse().getContentAsString()).path("data");
        String businessRecordId = regData.path("business").path("id").asString();
        String businessId = regData.path("business").path("businessId").asString();
        String hqBranchId = regData.path("defaultBranch").path("id").asString();

        var ownerTenant1 = jwt()
                .jwt(j -> j.subject("owner-1").claim("business_id", businessId))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var ownerTenant2 = jwt()
                .jwt(j -> j.subject("owner-2").claim("business_id", "other-biz-id"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var platformAdmin = jwt()
                .jwt(j -> j.subject("admin-1").claim("business_id", "11111111-1111-1111-1111-111111111111"))
                .authorities(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"));

        mockMvc.perform(get("/v1/businesses/current").with(ownerTenant1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Angkor Mini Mart"));

        mockMvc.perform(put("/v1/business-settings")
                        .with(ownerTenant1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiptFooter":"Thanks for shopping!",
                                  "taxRate":0.1000,
                                  "lowStockDefaultThreshold":15,
                                  "allowNegativeStock":false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lowStockDefaultThreshold").value(15));

        MvcResult branchResult = mockMvc.perform(post("/v1/branches")
                        .with(ownerTenant1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code":"SR-01",
                                  "name":"Siem Reap Branch",
                                  "address":"Pub Street, Siem Reap",
                                  "phone":"+85598765432"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("SR-01"))
                .andReturn();

        String secondBranchId = objectMapper.readTree(branchResult.getResponse().getContentAsString())
                .path("data").path("id").asString();

        // Tenant 2 cannot access Tenant 1's branches
        mockMvc.perform(get("/v1/branches/{id}", secondBranchId).with(ownerTenant2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("BUSINESS_BRANCH_NOT_FOUND"));

        // HQ branch cannot be deleted
        mockMvc.perform(delete("/v1/branches/{id}", hqBranchId).with(ownerTenant1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("BUSINESS_BRANCH_HQ_DELETE_FORBIDDEN"));

        // Secondary branch can be deleted
        mockMvc.perform(delete("/v1/branches/{id}", secondBranchId).with(ownerTenant1))
                .andExpect(status().isNoContent());

        // Non-admin cannot access platform admin endpoints
        mockMvc.perform(get("/v1/admin/businesses").with(ownerTenant1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        // Platform admin can list, suspend, and activate regardless of their own JWT business_id claim
        mockMvc.perform(get("/v1/admin/businesses").with(platformAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(post("/v1/admin/businesses/{id}/suspend", businessRecordId).with(platformAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUSPENDED"));

        mockMvc.perform(post("/v1/admin/businesses/{id}/activate", businessRecordId).with(platformAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }
}
