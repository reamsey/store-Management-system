package com.storesaas.platform.event;

import com.storesaas.platform.common.constant.PlatformConstants;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Publishes {@link EventEnvelope} messages to Kafka partitioned by {@code businessId} with correlation propagation.
 */
public class KafkaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = Objects.requireNonNull(kafkaTemplate, "kafkaTemplate must not be null");
    }

    public <T> CompletableFuture<SendResult<String, Object>> publish(String topic, EventEnvelope<T> envelope) {
        Objects.requireNonNull(topic, "topic must not be null");
        Objects.requireNonNull(envelope, "envelope must not be null");

        String partitionKey = (envelope.businessId() != null && !envelope.businessId().isBlank())
                ? envelope.businessId()
                : envelope.eventId().toString();

        ProducerRecord<String, Object> record = new ProducerRecord<>(topic, partitionKey, envelope);
        if (envelope.correlationId() != null && !envelope.correlationId().isBlank()) {
            record.headers().add(
                    PlatformConstants.CORRELATION_ID_HEADER,
                    envelope.correlationId().getBytes(StandardCharsets.UTF_8));
        }

        return kafkaTemplate.send(record).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event type={} eventId={} to topic={}",
                        envelope.type(), envelope.eventId(), topic, ex);
            } else {
                log.debug("Published event type={} eventId={} to topic={}",
                        envelope.type(), envelope.eventId(), topic);
            }
        });
    }
}
