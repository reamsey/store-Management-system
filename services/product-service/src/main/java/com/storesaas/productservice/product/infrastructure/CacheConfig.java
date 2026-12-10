package com.storesaas.productservice.product.infrastructure;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring Cache abstraction independently of the underlying cache provider (Redis or simple).
 */
@EnableCaching
@Configuration(proxyBeanMethods = false)
public class CacheConfig {
}
