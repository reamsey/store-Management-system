package com.storesaas.inventory.events.infrastructure;

import com.storesaas.inventory.events.infrastructure.InventoryEventPayloads.StockChangedPayload;
import com.storesaas.inventory.events.infrastructure.InventoryEventPayloads.StockLowPayload;
import com.storesaas.inventory.stock.domain.StockBalance;
import com.storesaas.inventory.stock.domain.StockMovementType;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
public class InventoryEventPublisher {

    public static final String EVENT_STOCK_CHANGED = "inventory.stock-changed.v1";
    public static final String EVENT_STOCK_LOW = "inventory.stock-low.v1";

    private static final Logger log = LoggerFactory.getLogger(InventoryEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final String topic;

    public InventoryEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            @Value("${inventory.kafka.topics.inventory:inventory.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.topic = topic;
    }

    public void publishStockChanged(
            StockBalance balance,
            StockMovementType movementType,
            String referenceType,
            UUID referenceId,
            BigDecimal qtyChanged,
            BigDecimal unitCost) {
        StockChangedPayload changed = new StockChangedPayload(
                balance.getId(),
                balance.getLocationId(),
                balance.getProductId(),
                balance.getVariantId(),
                movementType,
                referenceType,
                referenceId,
                qtyChanged,
                unitCost,
                balance.getOnHand(),
                balance.getAvailable(),
                Instant.now());
        publishAfterCommit(EVENT_STOCK_CHANGED, balance.getBusinessId(), changed);

        if (balance.isLowStock()) {
            StockLowPayload low = new StockLowPayload(
                    balance.getId(),
                    balance.getLocationId(),
                    balance.getProductId(),
                    balance.getVariantId(),
                    balance.getAvailable(),
                    balance.getReorderLevel(),
                    Instant.now());
            publishAfterCommit(EVENT_STOCK_LOW, balance.getBusinessId(), low);
        }
    }

    private <T> void publishAfterCommit(String eventType, String businessId, T payload) {
        KafkaEventPublisher publisher = publisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {}", eventType);
            return;
        }
        String tenantId = businessId != null ? businessId : TenantContext.requireBusinessId();
        EventEnvelope<T> envelope = EventEnvelope.of(eventType, 1, tenantId, payload);
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publisher.publish(topic, envelope);
                }
            });
        } else {
            publisher.publish(topic, envelope);
        }
    }
}
