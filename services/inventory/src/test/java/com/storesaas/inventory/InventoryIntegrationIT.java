package com.storesaas.inventory;

import com.storesaas.inventory.stock.domain.StockBalanceRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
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

class InventoryIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private StockBalanceRepository balanceRepository;

    @Autowired
    private KafkaEventPublisher kafkaEventPublisher;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void consumesGoodsReceivedIdempotentlyInPostgresAndKafka() throws Exception {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        String businessId = "biz-inv-pg-1";
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        EventEnvelope<Map<String, Object>> event = new EventEnvelope<>(
                UUID.randomUUID(),
                "purchase.goods-received.v1",
                1,
                Instant.now(),
                businessId,
                "corr-inv-it-1",
                Map.of(
                        "receiptId", UUID.randomUUID().toString(),
                        "branchId", branchId.toString(),
                        "locationId", locationId.toString(),
                        "lines", List.of(Map.of(
                                "productId", productId.toString(),
                                "qty", 10,
                                "unitCost", 4.50))));

        // Publish duplicate event twice; balance must only increase once (10, not 20)
        kafkaEventPublisher.publish("purchase.events", event).get();
        kafkaEventPublisher.publish("purchase.events", event).get();

        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            try (var _ = TenantContext.openScope(businessId)) {
                var page = balanceRepository.search(null, productId, org.springframework.data.domain.Pageable.unpaged());
                if (!page.isEmpty()) {
                    break;
                }
            }
            Thread.sleep(250);
        }

        try (var _ = TenantContext.openScope(businessId)) {
            var page = balanceRepository.search(null, productId, org.springframework.data.domain.Pageable.unpaged());
            assertThat(page.getContent()).hasSize(1);
            assertThat(page.getContent().getFirst().getOnHand()).isEqualByComparingTo(new BigDecimal("10.000"));
        }
    }
}
