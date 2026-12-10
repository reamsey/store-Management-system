package com.storesaas.productservice;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:product_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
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
class ProductServiceWebTest {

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
                .andExpect(jsonPath("$.info.title").value("Product Service API"))
                .andExpect(jsonPath("$.paths['/v1/products']").exists())
                .andExpect(jsonPath("$.paths['/v1/brands']").exists())
                .andExpect(jsonPath("$.paths['/v1/categories']").exists())
                .andExpect(jsonPath("$.paths['/v1/variants']").exists())
                .andExpect(jsonPath("$.paths['/v1/barcodes/lookup']").exists())
                .andExpect(jsonPath("$.paths['/v1/prices']").exists());
    }

    @Test
    void enforcesAuthenticationRoleAuthorizationAndValidation() throws Exception {
        mockMvc.perform(get("/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        mockMvc.perform(post("/v1/brands")
                        .with(jwt()
                                .jwt(j -> j.subject("cashier-1").claim("business_id", "biz-sec"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Denied Brand"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        mockMvc.perform(post("/v1/prices")
                        .with(jwt()
                                .jwt(j -> j.subject("owner-1").claim("business_id", "biz-sec"))
                                .authorities(new SimpleGrantedAuthority("ROLE_OWNER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId":"00000000-0000-0000-0000-000000000001",
                                  "sellingPrice":10.00,
                                  "costPrice":5.00,
                                  "currency":"EUR"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("COMMON_VALIDATION_ERROR"));
    }

    @Test
    void managesCatalogLifecycleAndEnforcesTenantIsolationAcrossEndpoints() throws Exception {
        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-1").claim("business_id", "biz-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-1").claim("business_id", "biz-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-2").claim("business_id", "biz-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        String brandId = extractId(mockMvc.perform(post("/v1/brands")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mekong Roasters","description":"Local beans"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.businessId").value("biz-web-1"))
                .andReturn());

        String parentCategoryId = extractId(mockMvc.perform(post("/v1/categories")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Beverages"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("beverages"))
                .andReturn());

        String childCategoryId = extractId(mockMvc.perform(post("/v1/categories")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Iced Coffee","parentId":"%s"}
                                """.formatted(parentCategoryId)))
                .andExpect(status().isCreated())
                .andReturn());

        mockMvc.perform(get("/v1/categories/tree").with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Beverages"))
                .andExpect(jsonPath("$.data[0].children[0].name").value("Iced Coffee"));

        String productId = extractId(mockMvc.perform(post("/v1/products")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Khmer Iced Latte",
                                  "description":"Sweet condensed milk latte",
                                  "categoryId":"%s",
                                  "brandId":"%s"
                                }
                                """.formatted(childCategoryId, brandId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Khmer Iced Latte"))
                .andReturn());

        String variantId = extractId(mockMvc.perform(post("/v1/variants")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId":"%s",
                                  "sku":"LATTE-MD",
                                  "name":"Medium 500ml",
                                  "optionValues":"size=M"
                                }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sku").value("LATTE-MD"))
                .andReturn());

        mockMvc.perform(post("/v1/barcodes")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId":"%s",
                                  "code":"8849990001112",
                                  "format":"EAN13",
                                  "primaryBarcode":true
                                }
                                """.formatted(variantId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/prices")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId":"%s",
                                  "sellingPrice":2.50,
                                  "costPrice":0.95,
                                  "currency":"USD"
                                }
                                """.formatted(variantId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/v1/barcodes/lookup")
                        .param("code", "8849990001112")
                        .with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productName").value("Khmer Iced Latte"))
                .andExpect(jsonPath("$.data.sku").value("LATTE-MD"))
                .andExpect(jsonPath("$.data.prices[0].currency").value("USD"))
                .andExpect(jsonPath("$.data.prices[0].sellingPrice").value(2.50));

        mockMvc.perform(get("/v1/products")
                        .param("query", "LATTE-MD")
                        .with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].variants[0].prices[0].currency").value("USD"));

        // Tenant 2 cannot read, update, or delete Tenant 1's resources
        mockMvc.perform(get("/v1/products/{id}", productId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(put("/v1/products/{id}", productId)
                        .with(ownerBiz2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Hijacked",
                                  "categoryId":"%s"
                                }
                                """.formatted(childCategoryId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(delete("/v1/products/{id}", productId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/v1/barcodes/lookup")
                        .param("code", "8849990001112")
                        .with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("PRODUCT_BARCODE_NOT_FOUND"));

        // Tenant 1 can still delete its own product
        mockMvc.perform(delete("/v1/products/{id}", productId).with(ownerBiz1))
                .andExpect(status().isNoContent());

        assertThat(productId).isNotBlank();
    }

    private String extractId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asString();
    }
}
