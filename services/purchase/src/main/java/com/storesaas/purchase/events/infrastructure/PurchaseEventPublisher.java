package com.storesaas.purchase.events.infrastructure;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.purchase.events.infrastructure.PurchaseEventPayloads.GoodsReceivedPayload;
import com.storesaas.purchase.events.infrastructure.PurchaseEventPayloads.PurchaseReturnCreatedPayload;
import com.storesaas.purchase.events.infrastructure.PurchaseEventPayloads.StockLinePayload;
import com.storesaas.purchase.receipt.domain.GoodsReceipt;
import com.storesaas.purchase.returns.domain.PurchaseReturn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.List;

@Component
public class PurchaseEventPublisher {

    public static final String EVENT_GOODS_RECEIVED = "purchase.goods-received.v1";
    public static final String EVENT_RETURN_CREATED = "purchase.return-created.v1";

    private static final Logger log = LoggerFactory.getLogger(PurchaseEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final String topic;

    public PurchaseEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            @Value("${purchase.kafka.topic:purchase.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.topic = topic;
    }

    public void publishGoodsReceived(GoodsReceipt receipt) {
        List<StockLinePayload> lines = receipt.getLines().stream()
                .map(l -> new StockLinePayload(l.getProductId(), l.getVariantId(), l.getQtyReceived(), l.getUnitCost()))
                .toList();
        GoodsReceivedPayload payload = new GoodsReceivedPayload(
                receipt.getId(),
                receipt.getReceiptNumber(),
                receipt.getPurchaseOrderId(),
                receipt.getBranchId(),
                receipt.getLocationId(),
                lines,
                Instant.now());
        publishAfterCommit(EVENT_GOODS_RECEIVED, receipt.getBusinessId(), payload);
    }

    public void publishReturnCreated(PurchaseReturn purchaseReturn) {
        List<StockLinePayload> lines = purchaseReturn.getLines().stream()
                .map(l -> new StockLinePayload(l.getProductId(), l.getVariantId(), l.getQtyReturned(), l.getUnitCost()))
                .toList();
        PurchaseReturnCreatedPayload payload = new PurchaseReturnCreatedPayload(
                purchaseReturn.getId(),
                purchaseReturn.getReturnNumber(),
                purchaseReturn.getPurchaseOrderId(),
                purchaseReturn.getSupplierId(),
                purchaseReturn.getBranchId(),
                purchaseReturn.getLocationId(),
                lines,
                Instant.now());
        publishAfterCommit(EVENT_RETURN_CREATED, purchaseReturn.getBusinessId(), payload);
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
