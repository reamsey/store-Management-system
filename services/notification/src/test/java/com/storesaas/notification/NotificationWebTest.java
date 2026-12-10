package com.storesaas.notification;

import com.storesaas.notification.inbox.application.NotificationService;
import com.storesaas.notification.inbox.domain.NotificationSeverity;
import com.storesaas.platform.common.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:notification_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class NotificationWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationService notificationService;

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
                .andExpect(jsonPath("$.info.title").value("Notification Service API"))
                .andExpect(jsonPath("$.paths['/v1/notifications']").exists())
                .andExpect(jsonPath("$.paths['/v1/notifications/unread-count']").exists())
                .andExpect(jsonPath("$.paths['/v1/notifications/stream']").exists());
    }

    @Test
    void listsMarksReadStreamsSseAndEnforcesTenantIsolation() throws Exception {
        UUID notifId;
        try (var _ = TenantContext.openScope("biz-notif-web-1")) {
            notifId = notificationService.recordAndDispatch(
                    "inventory.stock-low.v1",
                    "STORE_OWNER",
                    null,
                    "Low Stock",
                    "SKU-001 low stock",
                    NotificationSeverity.WARNING,
                    "PRODUCT",
                    UUID.randomUUID()).id();
        }

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-notif-1").claim("business_id", "biz-notif-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_STORE_OWNER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-notif-2").claim("business_id", "biz-notif-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_STORE_OWNER"));

        mockMvc.perform(get("/v1/notifications/unread-count").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));

        mockMvc.perform(patch("/v1/notifications/{id}/read", notifId).with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.readFlag").value(true));

        mockMvc.perform(post("/v1/notifications/read-all").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updatedCount").value(0));

        // SSE stream starts async handling cleanly
        mockMvc.perform(get("/v1/notifications/stream").with(ownerBiz1))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());

        // Cross-tenant read attempt -> 404 NOTIFICATION_NOT_FOUND
        mockMvc.perform(patch("/v1/notifications/{id}/read", notifId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOTIFICATION_NOT_FOUND"));
    }
}
