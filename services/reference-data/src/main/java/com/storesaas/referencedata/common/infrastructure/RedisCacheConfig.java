package com.storesaas.referencedata.common.infrastructure;

import com.storesaas.referencedata.currency.api.CurrencyDtos.CurrencyResponse;
import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.ExchangeRateResponse;
import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.PaymentMethodResponse;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.ProductTypeResponse;
import com.storesaas.referencedata.status.api.StatusDtos.StatusResponse;
import com.storesaas.referencedata.unit.api.UnitDtos.UnitResponse;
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
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

/**
 * Configures typed Jackson 3 Redis serializers and TTLs for global reference data and tenant exchange rates.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(RedisConnectionFactory.class)
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisCacheConfig {

    public static final String CACHE_UNITS = "ref_units";
    public static final String CACHE_PRODUCT_TYPES = "ref_product_types";
    public static final String CACHE_PAYMENT_METHODS = "ref_payment_methods";
    public static final String CACHE_CURRENCIES = "ref_currencies";
    public static final String CACHE_STATUSES = "ref_statuses";
    public static final String CACHE_EXCHANGE_RATES = "ref_exchange_rates";

    @Bean
    public RedisCacheManagerBuilderCustomizer referenceDataRedisCacheCustomizer(
            JsonMapper jsonMapper,
            @Value("${reference-data.cache.global-ttl-minutes:60}") long globalTtlMinutes,
            @Value("${reference-data.cache.exchange-rate-ttl-minutes:15}") long exchangeRateTtlMinutes) {
        RedisCacheConfiguration globalBase = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(globalTtlMinutes))
                .disableCachingNullValues();
        RedisCacheConfiguration rateBase = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(exchangeRateTtlMinutes))
                .disableCachingNullValues();

        return builder -> builder
                .withCacheConfiguration(CACHE_UNITS, globalBase.serializeValuesWith(
                        listPair(jsonMapper, UnitResponse.class)))
                .withCacheConfiguration(CACHE_PRODUCT_TYPES, globalBase.serializeValuesWith(
                        listPair(jsonMapper, ProductTypeResponse.class)))
                .withCacheConfiguration(CACHE_PAYMENT_METHODS, globalBase.serializeValuesWith(
                        listPair(jsonMapper, PaymentMethodResponse.class)))
                .withCacheConfiguration(CACHE_CURRENCIES, globalBase.serializeValuesWith(
                        listPair(jsonMapper, CurrencyResponse.class)))
                .withCacheConfiguration(CACHE_STATUSES, globalBase.serializeValuesWith(
                        listPair(jsonMapper, StatusResponse.class)))
                .withCacheConfiguration(CACHE_EXCHANGE_RATES, rateBase.serializeValuesWith(
                        SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(jsonMapper, ExchangeRateResponse.class))));
    }

    private static <T> SerializationPair<List<T>> listPair(JsonMapper jsonMapper, Class<T> elementType) {
        JavaType listType = jsonMapper.getTypeFactory().constructCollectionType(List.class, elementType);
        return SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(jsonMapper, listType));
    }
}
