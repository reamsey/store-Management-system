package com.storesaas.platform.event;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Auto-configuration registering {@link KafkaEventPublisher} and {@link IdempotentEventConsumer}.
 */
@AutoConfiguration(afterName = {
        "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration",
        "org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration"
})
public class PlatformEventAutoConfiguration {

    @Bean
    @ConditionalOnBean(KafkaTemplate.class)
    @ConditionalOnMissingBean
    public KafkaEventPublisher kafkaEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        return new KafkaEventPublisher(kafkaTemplate);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(JdbcTemplate.class)
    @ConditionalOnBean(JdbcTemplate.class)
    static class JdbcProcessedEventStoreConfiguration {

        @Bean
        @ConditionalOnMissingBean(ProcessedEventStore.class)
        public ProcessedEventStore jdbcProcessedEventStore(JdbcTemplate jdbcTemplate) {
            return new JdbcProcessedEventStore(jdbcTemplate);
        }
    }

    @Bean
    @ConditionalOnMissingBean(ProcessedEventStore.class)
    public ProcessedEventStore defaultProcessedEventStore() {
        return new InMemoryProcessedEventStore();
    }

    @Bean
    @ConditionalOnMissingBean
    public IdempotentEventConsumer idempotentEventConsumer(ProcessedEventStore processedEventStore) {
        return new IdempotentEventConsumer(processedEventStore);
    }
}
