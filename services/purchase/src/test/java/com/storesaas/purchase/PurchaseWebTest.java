package com.storesaas.purchase;

import com.storesaas.purchase.clients.infrastructure.ProcurementReferenceValidator;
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
        "spring.datasource.url=jdbc:h2:mem:purchase_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "purchase.clients.validate-remote=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class PurchaseWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private ProcurementReferenceValidator referenceValidator;

    @Test
    void exposesHealthAndOpenApiDocsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Purchase Service API"))
                .andExpect(jsonPath("$.paths['/v1/purchases/orders']").exists())
                .andExpect(jsonPath("$.paths['/v1/purchases/receipts']").exists())
                .andExpect(jsonPath("$.paths['/v1/purchases/returns']").exists());
    }

    @Test
    void createsApprovesReceivesAndIsolatesPurchaseOrdersByTenant() throws Exception {
        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-po-1").claim("business_id", "biz-po-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-po-1").claim("business_id", "biz-po-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-po-2").claim("business_id", "biz-po-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        UUID supplierId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        // Cashier cannot create PO
        mockMvc.perform(post("/v1/purchases/orders")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierId":"%s",
                                  "branchId":"%s",
                                  "lines":[{"productId":"%s","qtyOrdered":5,"unitCost":4.00}]
                                }
                                """.formatted(supplierId, branchId, productId)))
                .andExpect(status().isForbidden());

        MvcResult poRes = mockMvc.perform(post("/v1/purchases/orders")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "supplierId":"%s",
                                  "branchId":"%s",
                                  "currency":"USD",
                                  "lines":[{"productId":"%s","qtyOrdered":10,"unitCost":3.50}]
                                }
                                """.formatted(supplierId, branchId, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.totalAmount").value(35.0))
                .andReturn();

        UUID poId = UUID.fromString(
                objectMapper.readTree(poRes.getResponse().getContentAsString())
                        .get("data").get("id").asString());

        mockMvc.perform(post("/v1/purchases/orders/{id}/approve", poId).with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(post("/v1/purchases/receipts")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "purchaseOrderId":"%s",
                                  "branchId":"%s",
                                  "locationId":"%s",
                                  "confirmImmediately":true,
                                  "lines":[{"productId":"%s","qtyReceived":10,"unitCost":3.50}]
                                }
                                """.formatted(poId, branchId, locationId, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        mockMvc.perform(get("/v1/purchases/orders/{id}", poId).with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RECEIVED"));

        // Tenant isolation
        mockMvc.perform(get("/v1/purchases/orders/{id}", poId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PURCHASE_ORDER_NOT_FOUND"));
    }
}
