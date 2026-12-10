package com.storesaas.productservice.product.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.productservice.product.api.ProductDtos.BarcodeLookupResponse;
import com.storesaas.productservice.product.api.ProductDtos.PriceResponse;
import com.storesaas.productservice.product.api.ProductDtos.ProductResponse;
import com.storesaas.productservice.product.api.ProductDtos.VariantSummaryResponse;
import com.storesaas.productservice.product.domain.Barcode;
import com.storesaas.productservice.product.domain.BarcodeRepository;
import com.storesaas.productservice.product.domain.Price;
import com.storesaas.productservice.product.domain.PriceRepository;
import com.storesaas.productservice.product.domain.Product;
import com.storesaas.productservice.product.domain.ProductErrorCode;
import com.storesaas.productservice.product.domain.ProductRepository;
import com.storesaas.productservice.product.domain.ProductVariant;
import com.storesaas.productservice.product.domain.ProductVariantRepository;
import com.storesaas.productservice.product.infrastructure.RedisCacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cache-backed read service for product detail and POS barcode lookups.
 */
@Service
public class ProductCacheReader {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final BarcodeRepository barcodeRepository;
    private final PriceRepository priceRepository;
    private final ProductMapper productMapper;

    public ProductCacheReader(
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            BarcodeRepository barcodeRepository,
            PriceRepository priceRepository,
            ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.barcodeRepository = barcodeRepository;
        this.priceRepository = priceRepository;
        this.productMapper = productMapper;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = RedisCacheConfig.CACHE_PRODUCTS, key = "#businessId + ':' + #productId")
    public ProductResponse getProduct(String businessId, UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
        return assembleProductResponses(List.of(product)).getFirst();
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = RedisCacheConfig.CACHE_BARCODES, key = "#businessId + ':' + #normalizedCode")
    public BarcodeLookupResponse lookupBarcode(String businessId, String normalizedCode) {
        Barcode barcode = barcodeRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new BusinessException(
                        ProductErrorCode.BARCODE_NOT_FOUND,
                        "Barcode not found: " + normalizedCode));

        ProductVariant variant = variantRepository.findById(barcode.getVariantId())
                .orElseThrow(() -> new BusinessException(ProductErrorCode.VARIANT_NOT_FOUND));
        Product product = productRepository.findById(variant.getProductId())
                .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));

        List<PriceResponse> prices = priceRepository.findByVariantId(variant.getId()).stream()
                .map(productMapper::toPriceResponse)
                .toList();

        UUID imageMediaId = variant.getImageMediaId() != null
                ? variant.getImageMediaId()
                : product.getPrimaryImageMediaId();

        return new BarcodeLookupResponse(
                product.getId(),
                product.getName(),
                product.getCategoryId(),
                product.getBrandId(),
                product.getUnitId(),
                product.getProductTypeId(),
                variant.getId(),
                variant.getSku(),
                variant.getName(),
                barcode.getCode(),
                barcode.getFormat(),
                imageMediaId,
                product.isActive() && variant.isActive(),
                prices);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> assembleProductResponses(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<UUID> productIds = products.stream().map(Product::getId).toList();
        List<ProductVariant> variants = variantRepository.findByProductIdIn(productIds);
        List<UUID> variantIds = variants.stream().map(ProductVariant::getId).toList();

        Map<UUID, List<Barcode>> barcodesByVariant = variantIds.isEmpty()
                ? Map.of()
                : barcodeRepository.findByVariantIdIn(variantIds).stream()
                        .collect(Collectors.groupingBy(Barcode::getVariantId));

        Map<UUID, List<Price>> pricesByVariant = variantIds.isEmpty()
                ? Map.of()
                : priceRepository.findByVariantIdIn(variantIds).stream()
                        .collect(Collectors.groupingBy(Price::getVariantId));

        Map<UUID, List<VariantSummaryResponse>> variantsByProduct = variants.stream()
                .collect(Collectors.groupingBy(
                        ProductVariant::getProductId,
                        Collectors.mapping(
                                v -> productMapper.toVariantSummary(
                                        v,
                                        barcodesByVariant.getOrDefault(v.getId(), List.of()),
                                        pricesByVariant.getOrDefault(v.getId(), List.of())),
                                Collectors.toList())));

        return products.stream()
                .map(p -> productMapper.toProductResponse(
                        p,
                        variantsByProduct.getOrDefault(p.getId(), List.of())))
                .toList();
    }
}
