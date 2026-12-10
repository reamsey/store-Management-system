package com.storesaas.platform.event;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.CorrelationIdContext;
import com.storesaas.platform.common.context.TenantContext;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformEventTests {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        CorrelationIdContext.clear();
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishesEventEnvelopeWithBusinessKeyAndCorrelationHeader() {
        CorrelationIdContext.setCorrelationId("corr-evt-1");
        KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        KafkaEventPublisher publisher = new KafkaEventPublisher(kafkaTemplate);
        EventEnvelope<String> envelope = EventEnvelope.of("sale.completed", 1, "biz-10", "sale-99");

        publisher.publish("sales.events", envelope);

        ArgumentCaptor<ProducerRecord<String, Object>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());

        ProducerRecord<String, Object> record = captor.getValue();
        assertThat(record.topic()).isEqualTo("sales.events");
        assertThat(record.key()).isEqualTo("biz-10");
        assertThat(record.value()).isEqualTo(envelope);
        assertThat(new String(
                record.headers().lastHeader(PlatformConstants.CORRELATION_ID_HEADER).value(),
                StandardCharsets.UTF_8)).isEqualTo("corr-evt-1");
    }

    @Test
    void deduplicatesEventsByEventIdAndBindsTenantContext() {
        InMemoryProcessedEventStore store = new InMemoryProcessedEventStore();
        IdempotentEventConsumer consumer = new IdempotentEventConsumer(store);

        CorrelationIdContext.setCorrelationId("corr-evt-2");
        EventEnvelope<String> envelope = EventEnvelope.of("inventory.adjusted", 1, "biz-77", "sku-1");
        CorrelationIdContext.clear();

        AtomicInteger invocations = new AtomicInteger();
        AtomicReference<String> observedTenant = new AtomicReference<>();

        boolean first = consumer.consume(envelope, evt -> {
            invocations.incrementAndGet();
            observedTenant.set(TenantContext.getBusinessId().orElse(null));
        });
        boolean duplicate = consumer.consume(envelope, evt -> invocations.incrementAndGet());

        assertThat(first).isTrue();
        assertThat(duplicate).isFalse();
        assertThat(invocations.get()).isEqualTo(1);
        assertThat(observedTenant.get()).isEqualTo("biz-77");
        assertThat(TenantContext.getBusinessId()).isEmpty();
    }

    @Test
    void ordersAfterKafkaAndJdbcAndRegistersPublisherAndJdbcStore() {
        AutoConfiguration annotation = PlatformEventAutoConfiguration.class.getAnnotation(AutoConfiguration.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.afterName()).containsExactlyInAnyOrder(
                "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration",
                "org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration");

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(PlatformEventAutoConfiguration.class))
                .withBean(KafkaTemplate.class, () -> mock(KafkaTemplate.class))
                .withBean(JdbcTemplate.class, () -> mock(JdbcTemplate.class))
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(KafkaEventPublisher.class);
                    assertThat(ctx).hasSingleBean(JdbcProcessedEventStore.class);
                    assertThat(ctx).hasSingleBean(IdempotentEventConsumer.class);
                });
    }
}
