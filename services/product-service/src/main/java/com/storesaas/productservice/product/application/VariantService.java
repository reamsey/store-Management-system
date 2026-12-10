package com.storesaas.productservice.product.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.product.api.ProductDtos.CreateVariantRequest;
import com.storesaas.productservice.product.api.ProductDtos.UpdateVariantRequest;
import com.storesaas.productservice.product.api.ProductDtos.VariantResponse;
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

import java.util.UUID;

@Service
public class VariantService {

    private final ProductVariantRepository variantRepository;
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ProductCacheInvalidator cacheInvalidator;
    private final ProductEventPublisher eventPublisher;

    public VariantService(
            ProductVariantRepository variantRepository,
            ProductRepository productRepository,
            ProductMapper productMapper,
            ProductCacheInvalidator cacheInvalidator,
            ProductEventPublisher eventPublisher) {
        this.variantRepository = variantRepository;
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.cacheInvalidator = cacheInvalidator;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public VariantResponse create(CreateVariantRequest request) {
        Product product = findProduct(request.productId());
        String sku = request.sku().trim();
        if (variantRepository.existsBySkuIgnoreCase(sku)) {
            throw new BusinessException(ProductErrorCode.VARIANT_SKU_EXISTS, "SKU already exists: " + sku);
        }

        ProductVariant variant = new ProductVariant();
        variant.setProductId(product.getId());
        variant.setSku(sku);
        variant.setName(request.name().trim());
        variant.setOptionValues(request.optionValues());
        variant.setImageMediaId(request.imageMediaId());
        variant.setActive(request.active() == null || request.active());

        ProductVariant saved = variantRepository.save(variant);
        cacheInvalidator.evictProduct(TenantContext.requireBusinessId(), product.getId());
        eventPublisher.publishUpdated(product);
        return productMapper.toVariantResponse(saved);
    }

    @Transactional(readOnly = true)
    public VariantResponse getById(UUID id) {
        return productMapper.toVariantResponse(findVariant(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<VariantResponse> list(UUID productId, PageRequestParams params) {
        Pageable pageable = PaginationSupport.toPageable(params);
        Page<ProductVariant> page = productId != null
                ? variantRepository.findByProductId(productId, pageable)
                : variantRepository.findAll(pageable);
        return PaginationSupport.toPageResponse(page, productMapper::toVariantResponse);
    }

    @Transactional
    public VariantResponse update(UUID id, UpdateVariantRequest request) {
        ProductVariant variant = findVariant(id);
        String sku = request.sku().trim();
        if (variantRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new BusinessException(ProductErrorCode.VARIANT_SKU_EXISTS, "SKU already exists: " + sku);
        }

        variant.setSku(sku);
        variant.setName(request.name().trim());
        variant.setOptionValues(request.optionValues());
        variant.setImageMediaId(request.imageMediaId());
        if (request.active() != null) {
            variant.setActive(request.active());
        }

        ProductVariant saved = variantRepository.save(variant);
        cacheInvalidator.evictForVariant(TenantContext.requireBusinessId(), saved.getId(), saved.getProductId());
        eventPublisher.publishUpdated(findProduct(saved.getProductId()));
        return productMapper.toVariantResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        ProductVariant variant = findVariant(id);
        Product product = findProduct(variant.getProductId());
        cacheInvalidator.evictForVariant(TenantContext.requireBusinessId(), variant.getId(), product.getId());
        variantRepository.delete(variant);
        eventPublisher.publishUpdated(product);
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
