package com.storesaas.productservice.product.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.product.api.ProductDtos.CreatePriceRequest;
import com.storesaas.productservice.product.api.ProductDtos.PriceResponse;
import com.storesaas.productservice.product.api.ProductDtos.UpdatePriceRequest;
import com.storesaas.productservice.product.domain.Price;
import com.storesaas.productservice.product.domain.PriceRepository;
import com.storesaas.productservice.product.domain.Product;
import com.storesaas.productservice.product.domain.ProductErrorCode;
import com.storesaas.productservice.product.domain.ProductRepository;
import com.storesaas.productservice.product.domain.ProductVariant;
import com.storesaas.productservice.product.domain.ProductVariantRepository;
import com.storesaas.productservice.product.infrastructure.ProductCacheInvalidator;
import com.storesaas.productservice.product.infrastructure.ProductEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class PriceService {

    private final PriceRepository priceRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ProductCacheInvalidator cacheInvalidator;
    private final ProductEventPublisher eventPublisher;

    public PriceService(
            PriceRepository priceRepository,
            ProductVariantRepository variantRepository,
            ProductRepository productRepository,
            ProductMapper productMapper,
            ProductCacheInvalidator cacheInvalidator,
            ProductEventPublisher eventPublisher) {
        this.priceRepository = priceRepository;
        this.variantRepository = variantRepository;
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.cacheInvalidator = cacheInvalidator;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public PriceResponse create(CreatePriceRequest request) {
        ProductVariant variant = findVariant(request.variantId());
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        if (priceRepository.existsByVariantIdAndCurrencyIgnoreCase(variant.getId(), currency)) {
            throw new BusinessException(ProductErrorCode.PRICE_CURRENCY_EXISTS,
                    "Price already exists for variant and currency: " + currency);
        }

        Price price = new Price();
        price.setVariantId(variant.getId());
        price.setSellingPrice(request.sellingPrice());
        price.setCostPrice(request.costPrice());
        price.setCurrency(currency);
        price.setActive(request.active() == null || request.active());

        Price saved = priceRepository.save(price);
        cacheInvalidator.evictForVariant(TenantContext.requireBusinessId(), variant.getId(), variant.getProductId());
        eventPublisher.publishUpdated(findProduct(variant.getProductId()));
        return productMapper.toPriceResponse(saved);
    }

    @Transactional(readOnly = true)
    public PriceResponse getById(UUID id) {
        return productMapper.toPriceResponse(findPrice(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<PriceResponse> list(UUID variantId, PageRequestParams params) {
        Pageable pageable = PaginationSupport.toPageable(params);
        Page<Price> page = variantId != null
                ? priceRepository.findByVariantId(variantId, pageable)
                : priceRepository.findAll(pageable);
        return PaginationSupport.toPageResponse(page, productMapper::toPriceResponse);
    }

    @Transactional
    public PriceResponse update(UUID id, UpdatePriceRequest request) {
        Price price = findPrice(id);
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        if (priceRepository.existsByVariantIdAndCurrencyIgnoreCaseAndIdNot(price.getVariantId(), currency, id)) {
            throw new BusinessException(ProductErrorCode.PRICE_CURRENCY_EXISTS,
                    "Price already exists for variant and currency: " + currency);
        }

        price.setSellingPrice(request.sellingPrice());
        price.setCostPrice(request.costPrice());
        price.setCurrency(currency);
        if (request.active() != null) {
            price.setActive(request.active());
        }

        Price saved = priceRepository.save(price);
        ProductVariant variant = findVariant(saved.getVariantId());
        cacheInvalidator.evictForVariant(TenantContext.requireBusinessId(), variant.getId(), variant.getProductId());
        eventPublisher.publishUpdated(findProduct(variant.getProductId()));
        return productMapper.toPriceResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Price price = findPrice(id);
        ProductVariant variant = findVariant(price.getVariantId());
        Product product = findProduct(variant.getProductId());
        cacheInvalidator.evictForVariant(TenantContext.requireBusinessId(), variant.getId(), product.getId());
        priceRepository.delete(price);
        eventPublisher.publishUpdated(product);
    }

    private Price findPrice(UUID id) {
        return priceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.PRICE_NOT_FOUND));
    }

    private ProductVariant findVariant(UUID id) {
        return variantRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.VARIANT_NOT_FOUND));
    }

    private Product findProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
    }
}
