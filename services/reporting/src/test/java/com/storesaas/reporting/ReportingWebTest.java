package com.storesaas.reporting;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.reporting.dashboard.application.ReportingService;
import com.storesaas.reporting.dashboard.application.ReportingService.SaleLineInput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reporting_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.cache.type=simple",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration,org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration,org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class ReportingWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReportingService reportingService;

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
                .andExpect(jsonPath("$.info.title").value("Reporting Service API"))
                .andExpect(jsonPath("$.paths['/v1/reports/dashboard']").exists())
                .andExpect(jsonPath("$.paths['/v1/reports/sales/export']").exists())
                .andExpect(jsonPath("$.paths['/v1/reports/profit']").exists())
                .andExpect(jsonPath("$.paths['/v1/reports/daily-closing']").exists());
    }

    @Test
    void returnsTenantScopedDashboardProfitCsvExportAndLowStock() throws Exception {
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        try (var _ = TenantContext.openScope("biz-rep-web-1")) {
            reportingService.applySaleCompleted(
                    branchId,
                    "cashier-web-1",
                    "USD",
                    new BigDecimal("90.00"),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    List.of(new SaleLineInput(productId, new BigDecimal("3"), new BigDecimal("90.00"), new BigDecimal("18.00"))),
                    Instant.parse("2026-12-10T11:00:00Z"));
            reportingService.applyStockChanged(
                    locationId, productId, null, new BigDecimal("18.00"), new BigDecimal("2.000"), new BigDecimal("2.000"));
            reportingService.applyStockLow(locationId, productId, null, new BigDecimal("2.000"));
            reportingService.applyPaymentCompleted("CASH", "USD", new BigDecimal("90.00"), Instant.parse("2026-12-10T11:00:00Z"));
        }

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-rep-1").claim("business_id", "biz-rep-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_STORE_OWNER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-rep-2").claim("business_id", "biz-rep-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_STORE_OWNER"));

        mockMvc.perform(get("/v1/reports/dashboard")
                        .with(ownerBiz1)
                        .param("fromDate", "2026-12-10")
                        .param("toDate", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSalesCount").value(1))
                .andExpect(jsonPath("$.data.grossRevenue").value(90.00))
                .andExpect(jsonPath("$.data.cogsTotal").value(54.00))
                .andExpect(jsonPath("$.data.grossProfit").value(36.00))
                .andExpect(jsonPath("$.data.lowStockItemCount").value(1));

        mockMvc.perform(get("/v1/reports/sales/export")
                        .with(ownerBiz1)
                        .param("fromDate", "2026-12-10")
                        .param("toDate", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(content().string(containsString("reportDate,branchId,cashierId,currency,saleCount,grossRevenue")))
                .andExpect(content().string(containsString("cashier-web-1")));

        mockMvc.perform(get("/v1/reports/stock")
                        .with(ownerBiz1)
                        .param("lowStockOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].lowStock").value(true));

        mockMvc.perform(get("/v1/reports/daily-closing")
                        .with(ownerBiz1)
                        .param("reportDate", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentBreakdown[0].paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.data.paymentBreakdown[0].netTotal").value(90.00));

        // Tenant isolation: biz 2 sees zero metrics
        mockMvc.perform(get("/v1/reports/dashboard")
                        .with(ownerBiz2)
                        .param("fromDate", "2026-12-10")
                        .param("toDate", "2026-12-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalSalesCount").value(0))
                .andExpect(jsonPath("$.data.grossRevenue").value(0));
    }
}
