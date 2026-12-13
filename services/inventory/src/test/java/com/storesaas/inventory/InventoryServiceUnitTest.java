package com.storesaas.inventory;

import com.storesaas.inventory.common.application.InventoryMapper;
import com.storesaas.inventory.events.infrastructure.InventoryEventListener;
import com.storesaas.inventory.events.infrastructure.InventoryEventPublisher;
import com.storesaas.inventory.location.domain.WarehouseLocation;
import com.storesaas.inventory.location.domain.WarehouseLocationRepository;
import com.storesaas.inventory.stock.application.InventoryService;
import com.storesaas.inventory.stock.application.InventoryService.StockLineMutation;
import com.storesaas.inventory.stock.domain.StockAdjustmentRepository;
import com.storesaas.inventory.stock.domain.StockBalance;
import com.storesaas.inventory.stock.domain.StockBalanceRepository;
import com.storesaas.inventory.stock.domain.StockCountRepository;
import com.storesaas.inventory.stock.domain.StockMovement;
import com.storesaas.inventory.stock.domain.StockMovementRepository;
import com.storesaas.inventory.stock.domain.StockMovementType;
import com.storesaas.inventory.stock.domain.StockTransferRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.IdempotentEventConsumer;
import com.storesaas.platform.event.InMemoryProcessedEventStore;
import com.storesaas.platform.event.KafkaEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryServiceUnitTest {

    private final InventoryMapper mapper = Mappers.getMapper(InventoryMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void recordsMovementOnStockChangeAndPublishesLowStockWhenThresholdCrossed() {
        WarehouseLocationRepository locationRepo = mock(WarehouseLocationRepository.class);
        StockBalanceRepository balanceRepo = mock(StockBalanceRepository.class);
        StockMovementRepository movementRepo = mock(StockMovementRepository.class);
        StockAdjustmentRepository adjRepo = mock(StockAdjustmentRepository.class);
        StockTransferRepository transferRepo = mock(StockTransferRepository.class);
        StockCountRepository countRepo = mock(StockCountRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);

        InventoryEventPublisher eventPublisher = new InventoryEventPublisher(publisherProvider, "inventory.events");
        InventoryService service = new InventoryService(
                locationRepo, balanceRepo, movementRepo, adjRepo, transferRepo, countRepo,
                mapper, eventPublisher, new BigDecimal("5.000"));

        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        WarehouseLocation location = new WarehouseLocation();
        location.setId(locationId);
        location.setBusinessId("biz-inv-u1");
        when(locationRepo.existsById(locationId)).thenReturn(true);

        StockBalance[] balanceHolder = new StockBalance[1];
        when(balanceRepo.findForUpdate(locationId, productId, null))
                .thenAnswer(inv -> Optional.ofNullable(balanceHolder[0]));
        when(balanceRepo.saveAndFlush(any(StockBalance.class))).thenAnswer(inv -> {
            StockBalance b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            balanceHolder[0] = b;
            return b;
        });
        when(balanceRepo.save(any(StockBalance.class))).thenAnswer(inv -> {
            StockBalance b = inv.getArgument(0);
            balanceHolder[0] = b;
            return b;
        });

        try (var _ = TenantContext.openScope("biz-inv-u1")) {
            service.recordStockIn(branchId, locationId, "GOODS_RECEIPT", UUID.randomUUID(),
                    List.of(new StockLineMutation(productId, null, new BigDecimal("8.000"), new BigDecimal("4.00"))));
            assertThat(balanceHolder[0].getOnHand()).isEqualByComparingTo("8.000");

            // Sale drops available from 8 -> 3 (<= reorderLevel 5), triggering stock-changed + stock-low
            service.recordStockOut(branchId, locationId, "SALE", UUID.randomUUID(),
                    List.of(new StockLineMutation(productId, null, new BigDecimal("5.000"), null)));
            assertThat(balanceHolder[0].getAvailable()).isEqualByComparingTo("3.000");

            verify(movementRepo, times(2)).save(any(StockMovement.class));
            verify(kafkaPublisher, times(3)).publish(eq("inventory.events"), any(EventEnvelope.class));
        }
    }

    @Test
    void deduplicatesDuplicatePurchaseAndSalesKafkaEvents() {
        InventoryService inventoryService = mock(InventoryService.class);
        IdempotentEventConsumer idempotentConsumer = new IdempotentEventConsumer(new InMemoryProcessedEventStore());
        InventoryEventListener listener = new InventoryEventListener(new ObjectMapper(), idempotentConsumer, inventoryService);

        UUID eventId = UUID.randomUUID();
        UUID receiptId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        String goodsReceivedJson = """
                {
                  "eventId":"%s",
                  "type":"purchase.goods-received.v1",
                  "version":1,
                  "occurredAt":"2026-12-10T01:00:00Z",
                  "businessId":"biz-inv-evt-1",
                  "payload":{
                    "receiptId":"%s",
                    "branchId":"%s",
                    "locationId":"%s",
                    "lines":[{"productId":"%s","qty":10,"unitCost":2.50}]
                  }
                }
                """.formatted(eventId, receiptId, branchId, locationId, productId);

        listener.onPurchaseEvent(goodsReceivedJson);
        listener.onPurchaseEvent(goodsReceivedJson);

        verify(inventoryService, times(1)).recordStockIn(
                eq(branchId), eq(locationId), eq("GOODS_RECEIPT"), eq(receiptId), any());
    }

    @Test
    void deductsFromStockedBranchLocationWhenLocationIdIsNull() {
        WarehouseLocationRepository locationRepo = mock(WarehouseLocationRepository.class);
        StockBalanceRepository balanceRepo = mock(StockBalanceRepository.class);
        StockMovementRepository movementRepo = mock(StockMovementRepository.class);
        StockAdjustmentRepository adjRepo = mock(StockAdjustmentRepository.class);
        StockTransferRepository transferRepo = mock(StockTransferRepository.class);
        StockCountRepository countRepo = mock(StockCountRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);

        InventoryEventPublisher eventPublisher = new InventoryEventPublisher(publisherProvider, "inventory.events");
        InventoryService service = new InventoryService(
                locationRepo, balanceRepo, movementRepo, adjRepo, transferRepo, countRepo,
                mapper, eventPublisher, new BigDecimal("5.000"));

        UUID branchId = UUID.randomUUID();
        UUID stockedLocationId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();

        StockBalance stocked = new StockBalance();
        stocked.setId(UUID.randomUUID());
        stocked.setBusinessId("biz-inv-u2");
        stocked.setLocationId(stockedLocationId);
        stocked.setProductId(productId);
        stocked.setVariantId(variantId);
        stocked.increase(new BigDecimal("6.000"), new BigDecimal("3.00"));

        when(balanceRepo.findBranchBalancesForUpdate(branchId, productId, variantId))
                .thenReturn(List.of(stocked));
        when(balanceRepo.save(any(StockBalance.class))).thenAnswer(inv -> inv.getArgument(0));

        try (var _ = TenantContext.openScope("biz-inv-u2")) {
            service.recordStockOut(branchId, null, "SALE", UUID.randomUUID(),
                    List.of(new StockLineMutation(productId, variantId, new BigDecimal("3.000"), null)));

            assertThat(stocked.getOnHand()).isEqualByComparingTo("3.000");
            assertThat(stocked.getAvailable()).isEqualByComparingTo("3.000");
            verify(movementRepo, times(1)).save(any(StockMovement.class));
        }
    }
}
