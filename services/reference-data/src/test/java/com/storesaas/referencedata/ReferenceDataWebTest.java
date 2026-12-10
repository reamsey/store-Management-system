package com.storesaas.referencedata;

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
        "spring.datasource.url=jdbc:h2:mem:ref_data_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration,org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration,org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class ReferenceDataWebTest {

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
                .andExpect(jsonPath("$.info.title").value("Reference Data Service API"))
                .andExpect(jsonPath("$.paths['/v1/units']").exists())
                .andExpect(jsonPath("$.paths['/v1/product-types']").exists())
                .andExpect(jsonPath("$.paths['/v1/payment-methods']").exists())
                .andExpect(jsonPath("$.paths['/v1/currencies']").exists())
                .andExpect(jsonPath("$.paths['/v1/statuses']").exists())
                .andExpect(jsonPath("$.paths['/v1/exchange-rates']").exists())
                .andExpect(jsonPath("$.paths['/v1/exchange-rates/latest']").exists());
    }

    @Test
    void restrictsGlobalWritesToPlatformAdminWhileAllowingAuthenticatedReads() throws Exception {
        var adminJwt = jwt()
                .jwt(j -> j.subject("admin-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"));
        var ownerJwt = jwt()
                .jwt(j -> j.subject("owner-1").claim("business_id", "biz-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierJwt = jwt()
                .jwt(j -> j.subject("cashier-1").claim("business_id", "biz-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));

        mockMvc.perform(get("/v1/units"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        mockMvc.perform(post("/v1/units")
                        .with(ownerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code":"PACK",
                                  "nameEn":"Pack",
                                  "nameKm":"កញ្ចប់",
                                  "baseUnitCode":"PCS",
                                  "conversionToBase":6.0
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        mockMvc.perform(post("/v1/units")
                        .with(adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code":"PACK",
                                  "nameEn":"Pack",
                                  "nameKm":"កញ្ចប់",
                                  "baseUnitCode":"PCS",
                                  "conversionToBase":6.0
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("PACK"));

        mockMvc.perform(get("/v1/units").with(cashierJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("PACK"));
    }

    @Test
    void managesTenantScopedExchangeRatesAndIsolatesAcrossBusinesses() throws Exception {
        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-1").claim("business_id", "biz-rate-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-1").claim("business_id", "biz-rate-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-2").claim("business_id", "biz-rate-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        mockMvc.perform(post("/v1/exchange-rates")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fromCurrency":"USD",
                                  "toCurrency":"KHR",
                                  "rate":4100,
                                  "effectiveDate":"2026-12-09"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        String rateId = extractId(mockMvc.perform(post("/v1/exchange-rates")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fromCurrency":"USD",
                                  "toCurrency":"KHR",
                                  "rate":4100,
                                  "effectiveDate":"2026-12-09"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.businessId").value("biz-rate-1"))
                .andReturn());

        mockMvc.perform(get("/v1/exchange-rates/latest")
                        .param("fromCurrency", "USD")
                        .param("toCurrency", "KHR")
                        .param("asOfDate", "2026-12-09")
                        .with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rate").value(4100));

        // Tenant 2 cannot see or modify Tenant 1's exchange rate
        mockMvc.perform(get("/v1/exchange-rates/{id}", rateId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("REF_EXCHANGE_RATE_NOT_FOUND"));

        mockMvc.perform(put("/v1/exchange-rates/{id}", rateId)
                        .with(ownerBiz2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fromCurrency":"USD",
                                  "toCurrency":"KHR",
                                  "rate":4200,
                                  "effectiveDate":"2026-12-09"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("REF_EXCHANGE_RATE_NOT_FOUND"));

        mockMvc.perform(get("/v1/exchange-rates/latest")
                        .param("fromCurrency", "USD")
                        .param("toCurrency", "KHR")
                        .param("asOfDate", "2026-12-09")
                        .with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("REF_EXCHANGE_RATE_NOT_FOUND"));

        mockMvc.perform(delete("/v1/exchange-rates/{id}", rateId).with(ownerBiz1))
                .andExpect(status().isNoContent());
    }

    private String extractId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asString();
    }
}
