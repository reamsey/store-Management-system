package com.storesaas.subscription;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.subscription.subscription.application.SubscriptionService;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:subscription_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class SubscriptionWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SubscriptionService subscriptionService;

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
                .andExpect(jsonPath("$.info.title").value("Subscription Service API"))
                .andExpect(jsonPath("$.paths['/v1/subscriptions/plans']").exists())
                .andExpect(jsonPath("$.paths['/v1/subscriptions/current']").exists())
                .andExpect(jsonPath("$.paths['/v1/subscriptions/entitlements/check']").exists());
    }

    @Test
    void managesPlansSubscriptionsAndEntitlementChecks() throws Exception {
        mockMvc.perform(get("/v1/subscriptions/current"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-sub-1").claim("business_id", "biz-sub-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-sub-1").claim("business_id", "biz-sub-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var platformAdmin = jwt()
                .jwt(j -> j.subject("admin-sub-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"));

        // Seed trial subscription for biz-sub-web-1
        try (var _ = TenantContext.openScope("biz-sub-web-1")) {
            subscriptionService.startTrialForCurrentTenant();
        }

        // Cashier can read plans & check entitlements, but cannot create plans or change plan
        mockMvc.perform(get("/v1/subscriptions/plans").with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));

        mockMvc.perform(post("/v1/subscriptions/current/change-plan")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "planCode":"GROWTH" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        mockMvc.perform(get("/v1/subscriptions/current").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("TRIAL"))
                .andExpect(jsonPath("$.data.plan.code").value("STARTER"));

        // Upgrade to GROWTH
        mockMvc.perform(post("/v1/subscriptions/current/change-plan")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "planCode":"GROWTH", "autoRenew": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.plan.code").value("GROWTH"));

        // Entitlement check reflects GROWTH limits
        mockMvc.perform(post("/v1/subscriptions/entitlements/check")
                        .with(cashierBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "metric":"MAX_BRANCHES", "currentUsage": 2, "requestedIncrement": 1, "featureCode":"MULTI_BRANCH_TRANSFERS" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.allowed").value(true))
                .andExpect(jsonPath("$.data.limit").value(5));

        // Platform admin lists cross-tenant subscriptions
        mockMvc.perform(get("/v1/subscriptions").with(platformAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }
}
