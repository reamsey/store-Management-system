package com.storesaas.inventory;

import com.storesaas.inventory.stock.application.InventoryService;
import com.storesaas.inventory.stock.application.InventoryService.StockLineMutation;
import com.storesaas.platform.common.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:inventory_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class InventoryWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventoryService inventoryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void exposesHealthAndOpenApiDocsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Inventory Service API"))
                .andExpect(jsonPath("$.paths['/v1/inventory/locations']").exists())
                .andExpect(jsonPath("$.paths['/v1/inventory/balances']").exists())
                .andExpect(jsonPath("$.paths['/v1/inventory/transfers']").exists());
    }

    @Test
    void managesLocationsAdjustmentsTransfersAndStockCountsPerTenant() throws Exception {
        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-inv-1").claim("business_id", "biz-inv-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-inv-1").claim("business_id", "biz-inv-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));

        UUID branch1 = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        // Cashier cannot create warehouse locations
        mockMvc.perform(post("/v1/inventory/locations")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId":"%s", "code":"DENY", "name":"Denied", "defaultLocation":false }
                                """.formatted(branch1)))
                .andExpect(status().isForbidden());

        MvcResult loc1Res = mockMvc.perform(post("/v1/inventory/locations")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId":"%s", "code":"WH-A", "name":"Warehouse A", "defaultLocation":true }
                                """.formatted(branch1)))
                .andExpect(status().isCreated())
                .andReturn();
        UUID locA = UUID.fromString(objectMapper.readTree(loc1Res.getResponse().getContentAsString()).get("data").get("id").asString());

        MvcResult loc2Res = mockMvc.perform(post("/v1/inventory/locations")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId":"%s", "code":"WH-B", "name":"Warehouse B", "defaultLocation":false }
                                """.formatted(branch1)))
                .andExpect(status().isCreated())
                .andReturn();
        UUID locB = UUID.fromString(objectMapper.readTree(loc2Res.getResponse().getContentAsString()).get("data").get("id").asString());

        try (var _ = TenantContext.openScope("biz-inv-web-1")) {
            inventoryService.recordStockIn(branch1, locA, "GOODS_RECEIPT", UUID.randomUUID(),
                    List.of(new StockLineMutation(productId, null, new BigDecimal("20"), new BigDecimal("4.00"))));
        }

        // Transfer 5 units WH-A -> WH-B
        mockMvc.perform(post("/v1/inventory/transfers")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "fromLocationId":"%s", "toLocationId":"%s", "productId":"%s", "qty":5, "notes":"Rebalance" }
                                """.formatted(locA, locB, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mockMvc.perform(get("/v1/inventory/balances").with(cashierBiz1).param("locationId", locA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].onHand").value(15.0));

        mockMvc.perform(get("/v1/inventory/movements").with(ownerBiz1).param("productId", productId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(3));
    }
}
