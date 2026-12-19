package com.storesaas.sales;

import com.storesaas.sales.clients.infrastructure.SalesIntegrationGateway;
import com.storesaas.sales.clients.infrastructure.SalesIntegrationGateway.ResolvedPricing;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sales_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "sales.clients.remote-enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class SalesWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private SalesIntegrationGateway integrationGateway;

    @Test
    void exposesHealthAndOpenApiDocsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Sales Service API"))
                .andExpect(jsonPath("$.paths['/v1/sales/shifts/open']").exists())
                .andExpect(jsonPath("$.paths['/v1/sales/orders']").exists())
                .andExpect(jsonPath("$.paths['/v1/sales/returns']").exists());
    }

    @Test
    void requiresOpenShiftThenCreatesPendingPaymentSale() throws Exception {
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-sale-1").claim("business_id", "biz-sale-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));

        UUID branchId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        // Without open shift -> 409 SALES_SHIFT_REQUIRED
        mockMvc.perform(post("/v1/sales/orders")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "branchId":"%s",
                                  "paymentMethod":"CASH",
                                  "lines":[{"productId":"%s","qty":1}]
                                }
                                """.formatted(branchId, productId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SALES_SHIFT_REQUIRED"));

        // Open shift with dual USD + KHR deposit
        mockMvc.perform(post("/v1/sales/shifts/open")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "branchId":"%s",
                                  "openingCashUsd":50.00,
                                  "openingCashKhr":202500,
                                  "exchangeRate":4050,
                                  "currency":"USD"
                                }
                                """.formatted(branchId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.openingCash").value(100.0))
                .andExpect(jsonPath("$.data.openingCashUsd").value(50.0))
                .andExpect(jsonPath("$.data.openingCashKhr").value(202500.0));

        // Current seller sees their own open shift; another seller in the same business sees null
        mockMvc.perform(get("/v1/sales/shifts/current").param("branchId", branchId.toString()).with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.cashierUserId").value("cashier-sale-1"));

        var cashier2 = jwt()
                .jwt(j -> j.subject("cashier-sale-2").claim("business_id", "biz-sale-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        mockMvc.perform(get("/v1/sales/shifts/current").param("branchId", branchId.toString()).with(cashier2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());

        when(integrationGateway.resolveProductPricing(any(), any(), any(), any(), any(), any()))
                .thenReturn(new ResolvedPricing("Espresso", new BigDecimal("2.50"), new BigDecimal("0.80")));
        when(integrationGateway.initiatePayment(any(), any(), any(), any())).thenReturn(UUID.randomUUID());

        // Create sale order -> PENDING_PAYMENT
        var orderResult = mockMvc.perform(post("/v1/sales/orders")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "branchId":"%s",
                                  "paymentMethod":"CASH",
                                  "lines":[{"productId":"%s","qty":2}]
                                }
                                """.formatted(branchId, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.data.totalAmount").value(5.0))
                .andReturn();

        String body = orderResult.getResponse().getContentAsString();
        String saleNumber = body.replaceAll(".*\"saleNumber\":\"([^\"]+)\".*", "$1");
        String shiftId = body.replaceAll(".*\"shiftId\":\"([^\"]+)\".*", "$1");

        // Filter selling report by invoice number, shift, product, and mineOnly
        mockMvc.perform(get("/v1/sales/orders")
                        .param("invoiceNumber", saleNumber)
                        .param("shiftId", shiftId)
                        .param("productId", productId.toString())
                        .param("mineOnly", "true")
                        .with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].saleNumber").value(saleNumber));

        mockMvc.perform(get("/v1/sales/orders")
                        .param("mineOnly", "true")
                        .with(cashier2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0));

        mockMvc.perform(get("/v1/sales/returns").with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }
}
