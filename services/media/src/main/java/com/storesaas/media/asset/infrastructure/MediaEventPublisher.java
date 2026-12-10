package com.storesaas.media.asset.infrastructure;

import com.storesaas.media.asset.domain.MediaAsset;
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

import java.time.Instant;

@Component
public class MediaEventPublisher {

    public static final String EVENT_MEDIA_UPLOADED = "media.uploaded.v1";
    public static final String EVENT_MEDIA_DELETED = "media.deleted.v1";

    private static final Logger log = LoggerFactory.getLogger(MediaEventPublisher.class);

    private final ObjectProvider<KafkaEventPublisher> publisherProvider;
    private final String topic;

    public MediaEventPublisher(
            ObjectProvider<KafkaEventPublisher> publisherProvider,
            @Value("${media.kafka.topic:media.events}") String topic) {
        this.publisherProvider = publisherProvider;
        this.topic = topic;
    }

    public void publishUploaded(MediaAsset asset) {
        publish(EVENT_MEDIA_UPLOADED, asset);
    }

    public void publishDeleted(MediaAsset asset) {
        publish(EVENT_MEDIA_DELETED, asset);
    }

    private void publish(String eventType, MediaAsset asset) {
        KafkaEventPublisher publisher = publisherProvider.getIfAvailable();
        if (publisher == null) {
            log.debug("KafkaEventPublisher unavailable; skipping {} for asset {}", eventType, asset.getId());
            return;
        }
        String businessId = asset.getBusinessId() != null
                ? asset.getBusinessId()
                : TenantContext.requireBusinessId();
        MediaEventPayload payload = new MediaEventPayload(
                asset.getId(),
                asset.getOwnerType(),
                asset.getOwnerId(),
                asset.getBucket(),
                asset.getObjectKey(),
                asset.getThumbnailObjectKey(),
                asset.getContentType(),
                asset.getSizeBytes(),
                Instant.now());
        EventEnvelope<MediaEventPayload> envelope = EventEnvelope.of(eventType, 1, businessId, payload);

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
