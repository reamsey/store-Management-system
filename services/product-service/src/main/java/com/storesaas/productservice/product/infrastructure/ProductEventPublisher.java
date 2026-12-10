package com.storesaas.productservice.product.infrastructure;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.EventEnvelope;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.productservice.product.domain.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;

/**
 * Publishes versioned product lifecycle events through {@link KafkaEventPublisher}.
 */
@Component
public class ProductEventPublisher {

    public static final String EVENT_CREATED = "product.created.v1";
    public static final String EVENT_UPDATED = "product.updated.v1";
    public static final String EVENT_DELETED = "product.deleted.v1";

    private static final Logger log = LoggerFactory.getLogger(ProductEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider;
    private final String topic;

    public ProductEventPublisher(
            ObjectProvider<KafkaEventPublisher> kafkaEventPublisherProvider,
            @Value("${product-service.kafka.topic:product.events}") String topic) {
        this.kafkaEventPublisherProvider = kafkaEventPublisherProvider;
        this.topic = topic;
    }

    public void publishCreated(Product product) {
        publish(EVENT_CREATED, product);
    }

    public void publishUpdated(Product product) {
        publish(EVENT_UPDATED, product);
    }

    public void publishDeleted(Product product) {
        publish(EVENT_DELETED, product);
    }

    private void publish(String eventType, Product product) {
        KafkaEventPublisher publisher = kafkaEventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping event {} for product {}", eventType, product.getId());
            return;
        }
        String businessId = product.getBusinessId() != null
                ? product.getBusinessId()
                : TenantContext.requireBusinessId();
        ProductEventPayload payload = new ProductEventPayload(
                product.getId(),
                product.getName(),
                product.getCategoryId(),
                product.getBrandId(),
                product.getUnitId(),
                product.getProductTypeId(),
                product.isActive(),
                Instant.now());
        EventEnvelope<ProductEventPayload> envelope = EventEnvelope.of(eventType, 1, businessId, payload);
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
