package com.storesaas.sales.events.infrastructure;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.sales.clients.infrastructure.SalesIntegrationGateway;
import com.storesaas.sales.events.infrastructure.SalesEventPayloads.SaleCompletedPayload;
import com.storesaas.sales.events.infrastructure.SalesEventPayloads.SaleLineEventPayload;
import com.storesaas.sales.events.infrastructure.SalesEventPayloads.SalesReturnCreatedPayload;
import com.storesaas.sales.order.domain.SaleOrder;
import com.storesaas.sales.returns.domain.SalesReturn;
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
public class SalesEventPublisher {

    public static final String EVENT_SALE_COMPLETED = "sales.sale-completed.v1";
    public static final String EVENT_RETURN_CREATED = "sales.return-created.v1";

    private static final Logger log = LoggerFactory.getLogger(SalesEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final ObjectProvider<SalesIntegrationGateway> integrationGatewayProvider;
    private final String topic;

    public SalesEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            ObjectProvider<SalesIntegrationGateway> integrationGatewayProvider,
            @Value("${sales.kafka.topics.sales:sales.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.integrationGatewayProvider = integrationGatewayProvider;
        this.topic = topic;
    }

    public void publishSaleCompleted(SaleOrder order) {
        List<SaleLineEventPayload> lines = order.getLines().stream()
                .map(l -> new SaleLineEventPayload(
                        l.getProductId(), l.getVariantId(), l.getQty(),
                        l.getUnitPrice(), l.getUnitCost(), l.getLineTotal()))
                .toList();
        SalesIntegrationGateway gateway = integrationGatewayProvider.getIfAvailable();
        boolean allowNegativeStock = gateway != null && gateway.resolveAllowNegativeStock();
        SaleCompletedPayload payload = new SaleCompletedPayload(
                order.getId(),
                order.getSaleNumber(),
                order.getReceiptNumber(),
                order.getBranchId(),
                order.getLocationId(),
                order.getCashierUserId(),
                order.getCustomerId(),
                order.getPaymentMethod(),
                order.getPaymentId(),
                order.getCurrency(),
                order.getSubtotalAmount(),
                order.getLineDiscountTotal().add(order.getOrderDiscountAmount()),
                order.getTaxAmount(),
                order.getTotalAmount(),
                lines,
                allowNegativeStock,
                Instant.now());
        publishAfterCommit(EVENT_SALE_COMPLETED, order.getBusinessId(), payload);
    }

    public void publishReturnCreated(SalesReturn salesReturn) {
        List<SaleLineEventPayload> lines = salesReturn.getLines().stream()
                .map(l -> new SaleLineEventPayload(
                        l.getProductId(), l.getVariantId(), l.getQtyReturned(),
                        l.getUnitPrice(), l.getUnitCost(), l.getLineTotal()))
                .toList();
        SalesReturnCreatedPayload payload = new SalesReturnCreatedPayload(
                salesReturn.getId(),
                salesReturn.getReturnNumber(),
                salesReturn.getSaleOrderId(),
                salesReturn.getBranchId(),
                salesReturn.getLocationId(),
                salesReturn.getCurrency(),
                salesReturn.getRefundTotal(),
                lines,
                Instant.now());
        publishAfterCommit(EVENT_RETURN_CREATED, salesReturn.getBusinessId(), payload);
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
