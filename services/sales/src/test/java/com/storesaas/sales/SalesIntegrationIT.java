package com.storesaas.sales;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.sales.common.api.SalesDtos.CreateSaleOrderRequest;
import com.storesaas.sales.common.api.SalesDtos.OpenShiftRequest;
import com.storesaas.sales.common.api.SalesDtos.SaleLineInput;
import com.storesaas.sales.order.application.SalesService;
import com.storesaas.sales.order.domain.SaleOrderStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SalesIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private SalesService salesService;

    @Autowired
    private KafkaEventPublisher kafkaEventPublisher;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndCompletesSaleOnPaymentCompletedEvent() throws Exception {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        String businessId = "biz-sale-pg-1";
        UUID branchId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID saleId;

        try (var _ = TenantContext.openScope(businessId)) {
            salesService.openShift(new OpenShiftRequest(branchId, new BigDecimal("100.00"), "USD"));
            var sale = salesService.createSaleOrder(new CreateSaleOrderRequest(
                    branchId, null, null, "USD", BigDecimal.ZERO, BigDecimal.ZERO, "CASH",
                    List.of(new SaleLineInput(
                            productId, null, BigDecimal.TWO, BigDecimal.ZERO,
                            new BigDecimal("4.00"), new BigDecimal("2.00"), "Tea"))));
            assertThat(sale.status()).isEqualTo(SaleOrderStatus.PENDING_PAYMENT);
            saleId = sale.id();
        }

        EventEnvelope<Map<String, Object>> paymentCompleted = new EventEnvelope<>(
                UUID.randomUUID(),
                "payment.payment-completed.v1",
                1,
                Instant.now(),
                businessId,
                "corr-sale-it-1",
                Map.of(
                        "paymentId", UUID.randomUUID().toString(),
                        "referenceType", "SALE",
                        "referenceId", saleId.toString()));

        kafkaEventPublisher.publish("payment.events", paymentCompleted).get();

        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            try (var _ = TenantContext.openScope(businessId)) {
                if (salesService.getOrder(saleId).status() == SaleOrderStatus.COMPLETED) {
                    break;
                }
            }
            Thread.sleep(250);
        }

        try (var _ = TenantContext.openScope(businessId)) {
            var completed = salesService.getOrder(saleId);
            assertThat(completed.status()).isEqualTo(SaleOrderStatus.COMPLETED);
            assertThat(completed.receiptNumber()).endsWith("-000001");
            assertThat(salesService.getReceiptByOrderId(saleId).receiptNumber()).isEqualTo(completed.receiptNumber());
        }
    }
}
