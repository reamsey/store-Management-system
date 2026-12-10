package com.storesaas.reporting;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.reporting.dashboard.application.ReportingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReportingIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private KafkaEventPublisher kafkaEventPublisher;

    @Autowired
    private ReportingService reportingService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void projectsPurchaseInventoryPaymentAndSalesEventsIntoReports() throws Exception {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        String businessId = "biz-rep-pg-1";
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-10T12:00:00Z");
        LocalDate date = LocalDate.of(2026, 12, 10);

        kafkaEventPublisher.publish("purchase.events", new EventEnvelope<>(
                UUID.randomUUID(),
                "purchase.goods-received.v1",
                1,
                occurredAt,
                businessId,
                "corr-rep-1",
                Map.of(
                        "receiptId", UUID.randomUUID().toString(),
                        "branchId", branchId.toString(),
                        "locationId", locationId.toString(),
                        "lines", List.of(Map.of("productId", productId.toString(), "qty", 10, "unitCost", 4.00)),
                        "occurredAt", occurredAt.toString()))).get();

        kafkaEventPublisher.publish("inventory.events", new EventEnvelope<>(
                UUID.randomUUID(),
                "inventory.stock-changed.v1",
                1,
                occurredAt,
                businessId,
                "corr-rep-2",
                Map.of(
                        "locationId", locationId.toString(),
                        "productId", productId.toString(),
                        "unitCost", 4.00,
                        "onHand", 8.000,
                        "available", 8.000,
                        "occurredAt", occurredAt.toString()))).get();

        kafkaEventPublisher.publish("sales.events", new EventEnvelope<>(
                UUID.randomUUID(),
                "sales.sale-completed.v1",
                1,
                occurredAt,
                businessId,
                "corr-rep-3",
                Map.of(
                        "saleId", UUID.randomUUID().toString(),
                        "branchId", branchId.toString(),
                        "cashierId", "cashier-it-1",
                        "currency", "USD",
                        "totalAmount", 14.00,
                        "discountTotal", 0.00,
                        "taxAmount", 0.00,
                        "lines", List.of(Map.of(
                                "productId", productId.toString(),
                                "qty", 2,
                                "unitCost", 4.00,
                                "lineTotal", 14.00)),
                        "occurredAt", occurredAt.toString()))).get();

        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            try (var _ = TenantContext.openScope(businessId)) {
                var dash = reportingService.getDashboard(date, date, branchId);
                if (dash.totalSalesCount() == 1 && dash.totalPurchaseCost().compareTo(BigDecimal.ZERO) > 0) {
                    break;
                }
            }
            Thread.sleep(250);
        }

        try (var _ = TenantContext.openScope(businessId)) {
            var dash = reportingService.getDashboard(date, date, branchId);
            assertThat(dash.totalSalesCount()).isEqualTo(1);
            assertThat(dash.grossRevenue()).isEqualByComparingTo("14.00");
            assertThat(dash.cogsTotal()).isEqualByComparingTo("8.00");
            assertThat(dash.grossProfit()).isEqualByComparingTo("6.00");
            assertThat(dash.totalPurchaseCost()).isEqualByComparingTo("40.00");
            assertThat(dash.totalStockValuation()).isEqualByComparingTo("32.00");
        }
    }
}
