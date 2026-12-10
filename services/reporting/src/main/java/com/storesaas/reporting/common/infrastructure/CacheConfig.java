package com.storesaas.reporting.common.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

@EnableCaching
@Configuration(proxyBeanMethods = false)
public class CacheConfig {

    public static final String DASHBOARD_CACHE = "reporting_dashboard";

    @Bean
    @ConditionalOnClass(RedisConnectionFactory.class)
    @ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
    public RedisCacheManagerBuilderCustomizer reportingRedisCacheCustomizer(JsonMapper jsonMapper) {
        JacksonJsonRedisSerializer<Object> serializer = new JacksonJsonRedisSerializer<>(jsonMapper, Object.class);
        RedisCacheConfiguration baseConfig = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(serializer));

        return builder -> builder
                .withCacheConfiguration(DASHBOARD_CACHE, baseConfig.entryTtl(Duration.ofSeconds(60)));
    }
}
