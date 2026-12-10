package com.storesaas.productservice.product.infrastructure;

import com.storesaas.productservice.product.domain.Barcode;
import com.storesaas.productservice.product.domain.BarcodeRepository;
import com.storesaas.productservice.product.domain.ProductVariant;
import com.storesaas.productservice.product.domain.ProductVariantRepository;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Tenant-scoped cache eviction helper for product and barcode Redis caches.
 */
@Component
public class ProductCacheInvalidator {

    private final CacheManager cacheManager;
    private final ProductVariantRepository variantRepository;
    private final BarcodeRepository barcodeRepository;

    public ProductCacheInvalidator(
            CacheManager cacheManager,
            ProductVariantRepository variantRepository,
            BarcodeRepository barcodeRepository) {
        this.cacheManager = cacheManager;
        this.variantRepository = variantRepository;
        this.barcodeRepository = barcodeRepository;
    }

    public void evictProduct(String businessId, UUID productId) {
        evictKey(RedisCacheConfig.CACHE_PRODUCTS, businessId + ":" + productId);
    }

    public void evictBarcode(String businessId, String code) {
        if (code == null || code.isBlank()) {
            return;
        }
        evictKey(RedisCacheConfig.CACHE_BARCODES, businessId + ":" + code.trim().toUpperCase(Locale.ROOT));
    }

    public void evictForVariant(String businessId, UUID variantId, UUID productId) {
        evictProduct(businessId, productId);
        barcodeRepository.findByVariantId(variantId)
                .forEach(barcode -> evictBarcode(businessId, barcode.getCode()));
    }

    public void evictForProductAndBarcodes(String businessId, UUID productId) {
        evictProduct(businessId, productId);
        List<UUID> variantIds = variantRepository.findByProductId(productId).stream()
                .map(ProductVariant::getId)
                .toList();
        if (!variantIds.isEmpty()) {
            barcodeRepository.findByVariantIdIn(variantIds)
                    .forEach(barcode -> evictBarcode(businessId, barcode.getCode()));
        }
    }

    private void evictKey(String cacheName, String key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }
}
