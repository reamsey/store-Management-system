package com.storesaas.partner;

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
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:partner_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class PartnerWebTest {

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
                .andExpect(jsonPath("$.info.title").value("Partner Service API"))
                .andExpect(jsonPath("$.paths['/v1/partners/suppliers']").exists())
                .andExpect(jsonPath("$.paths['/v1/partners/customers']").exists())
                .andExpect(jsonPath("$.paths['/v1/partners/customers/quick']").exists());
    }

    @Test
    void managesSuppliersCustomersQuickCreateAndTenantIsolation() throws Exception {
        mockMvc.perform(get("/v1/partners/suppliers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-p-1").claim("business_id", "biz-part-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-p-1").claim("business_id", "biz-part-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-p-2").claim("business_id", "biz-part-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        // Cashier cannot create supplier
        mockMvc.perform(post("/v1/partners/suppliers")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code":"SUP-DENY", "name":"Denied Supplier" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        // Owner creates supplier + contact
        MvcResult supplierRes = mockMvc.perform(post("/v1/partners/suppliers")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code":"SUP-001", "name":"Angkor Beverage Co", "phone":"+85523111222" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("SUP-001"))
                .andReturn();

        UUID supplierId = UUID.fromString(
                objectMapper.readTree(supplierRes.getResponse().getContentAsString())
                        .get("data").get("id").asString());

        // Cashier quick-creates POS customer
        mockMvc.perform(post("/v1/partners/customers/quick")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name":"POS Walk-In", "phone":"+85512999111" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("POS Walk-In"))
                .andExpect(jsonPath("$.data.currency").value("USD"));

        // Search customer by phone
        mockMvc.perform(get("/v1/partners/customers").with(cashierBiz1).param("q", "999111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        // Cross-tenant isolation on supplier
        mockMvc.perform(get("/v1/partners/suppliers/{id}", supplierId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PARTNER_SUPPLIER_NOT_FOUND"));
    }
}
