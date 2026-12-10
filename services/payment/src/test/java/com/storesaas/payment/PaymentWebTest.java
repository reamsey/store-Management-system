package com.storesaas.payment;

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
        "spring.datasource.url=jdbc:h2:mem:payment_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class PaymentWebTest {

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
                .andExpect(jsonPath("$.info.title").value("Payment Service API"))
                .andExpect(jsonPath("$.paths['/v1/payments']").exists())
                .andExpect(jsonPath("$.paths['/v1/payments/{id}/confirm']").exists())
                .andExpect(jsonPath("$.paths['/v1/payments/{id}/refunds']").exists());
    }

    @Test
    void processesCashKhqrIdempotencyRefundsAndTenantIsolation() throws Exception {
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-pay-1").claim("business_id", "biz-pay-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-pay-1").claim("business_id", "biz-pay-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-pay-2").claim("business_id", "biz-pay-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        UUID saleId = UUID.randomUUID();
        MvcResult khqrRes = mockMvc.perform(post("/v1/payments")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey":"khqr-web-1",
                                  "method":"KHQR",
                                  "referenceType":"SALE",
                                  "referenceId":"%s",
                                  "amount":25.50,
                                  "currency":"USD"
                                }
                                """.formatted(saleId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.qrPayload").isNotEmpty())
                .andReturn();

        UUID paymentId = UUID.fromString(
                objectMapper.readTree(khqrRes.getResponse().getContentAsString())
                        .get("data").get("id").asString());

        // Retry with same idempotencyKey returns exact same paymentId
        mockMvc.perform(post("/v1/payments")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idempotencyKey":"khqr-web-1",
                                  "method":"KHQR",
                                  "referenceType":"SALE",
                                  "referenceId":"%s",
                                  "amount":25.50,
                                  "currency":"USD"
                                }
                                """.formatted(saleId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(paymentId.toString()));

        // Confirm KHQR payment
        mockMvc.perform(post("/v1/payments/{id}/confirm", paymentId)
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "externalReference":"KHQR-OK-1" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // Cashier cannot refund (OWNER/MANAGER/ACCOUNTANT only)
        mockMvc.perform(post("/v1/payments/{id}/refunds", paymentId)
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amount":5.00, "reason":"Customer return" }
                                """))
                .andExpect(status().isForbidden());

        // Owner refunds
        mockMvc.perform(post("/v1/payments/{id}/refunds", paymentId)
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amount":5.00, "reason":"Customer return" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(5.0));

        // Cross-tenant isolation
        mockMvc.perform(get("/v1/payments/{id}", paymentId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PAYMENT_NOT_FOUND"));
    }
}
