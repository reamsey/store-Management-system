package com.storesaas.inventory;

import com.storesaas.inventory.common.api.InventoryDtos.CreateLocationRequest;
import com.storesaas.inventory.stock.application.InventoryService;
import com.storesaas.inventory.stock.application.InventoryService.StockLineMutation;
import com.storesaas.inventory.stock.domain.StockBalanceRepository;
import com.storesaas.inventory.stock.domain.StockMovementRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:inventory_conc_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.maximum-pool-size=16",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
class InventoryConcurrencyTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private StockBalanceRepository balanceRepository;

    @Autowired
    private StockMovementRepository movementRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void handles50ParallelStockOutEventsWithoutLostUpdatesOrNegativeBalance() {
        UUID branchId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        String businessId = "biz-inv-conc-1";
        UUID locationId;

        try (var _ = TenantContext.openScope(businessId)) {
            locationId = inventoryService.createLocation(
                    new CreateLocationRequest(branchId, "CONC-WH", "Concurrency WH", true)).id();
            inventoryService.recordStockIn(
                    branchId, locationId, "GOODS_RECEIPT", UUID.randomUUID(),
                    List.of(new StockLineMutation(productId, null, new BigDecimal("30.000"), new BigDecimal("3.00"))));
        }

        int totalThreads = 50;
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        AtomicInteger otherErrors = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(16);
        try {
            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (int i = 0; i < totalThreads; i++) {
                futures.add(CompletableFuture.runAsync(() -> {
                    try (var _ = TenantContext.openScope(businessId)) {
                        inventoryService.recordStockOut(
                                branchId, locationId, "SALE", UUID.randomUUID(),
                                List.of(new StockLineMutation(productId, null, BigDecimal.ONE, null)));
                        succeeded.incrementAndGet();
                    } catch (BusinessException ex) {
                        insufficient.incrementAndGet();
                    } catch (Throwable ex) {
                        otherErrors.incrementAndGet();
                    }
                }, pool));
            }
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        } finally {
            pool.shutdown();
        }

        assertThat(otherErrors.get()).isZero();
        assertThat(succeeded.get()).isEqualTo(30);
        assertThat(insufficient.get()).isEqualTo(20);

        try (var _ = TenantContext.openScope(businessId)) {
            var balances = inventoryService.listBalances(locationId, productId, PageRequestParams.defaults()).content();
            assertThat(balances).hasSize(1);
            assertThat(balances.getFirst().onHand()).isEqualByComparingTo("0.000");
            assertThat(balances.getFirst().available()).isEqualByComparingTo("0.000");

            var movements = movementRepository.search(locationId, productId, org.springframework.data.domain.Pageable.unpaged());
            assertThat(movements.getTotalElements()).isEqualTo(31);
        }
    }
}
