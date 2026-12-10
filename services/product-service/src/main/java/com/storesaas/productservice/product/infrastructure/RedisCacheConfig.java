package com.storesaas.productservice.product.infrastructure;

import com.storesaas.productservice.product.api.ProductDtos.BarcodeLookupResponse;
import com.storesaas.productservice.product.api.ProductDtos.ProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

/**
 * Configures typed Jackson 3 Redis serializers and TTLs for product and barcode lookup caches.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RedisConnectionFactory.class)
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisCacheConfig {

    public static final String CACHE_PRODUCTS = "products";
    public static final String CACHE_BARCODES = "barcodes";

    @Bean
    public RedisCacheManagerBuilderCustomizer productRedisCacheCustomizer(
            JsonMapper jsonMapper,
            @Value("${product-service.cache.ttl-minutes:15}") long ttlMinutes) {
        Duration ttl = Duration.ofMinutes(ttlMinutes);
        RedisCacheConfiguration baseConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues();

        return builder -> builder
                .withCacheConfiguration(CACHE_PRODUCTS, baseConfig.serializeValuesWith(
                        SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(jsonMapper, ProductResponse.class))))
                .withCacheConfiguration(CACHE_BARCODES, baseConfig.serializeValuesWith(
                        SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(jsonMapper, BarcodeLookupResponse.class))));
    }
}
