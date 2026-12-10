package com.storesaas.productservice.product.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.brand.domain.BrandRepository;
import com.storesaas.productservice.category.domain.CategoryRepository;
import com.storesaas.productservice.product.api.ProductDtos.CreateProductRequest;
import com.storesaas.productservice.product.api.ProductDtos.ProductResponse;
import com.storesaas.productservice.product.api.ProductDtos.UpdateProductRequest;
import com.storesaas.productservice.product.domain.Product;
import com.storesaas.productservice.product.domain.ProductErrorCode;
import com.storesaas.productservice.product.domain.ProductRepository;
import com.storesaas.productservice.product.infrastructure.ProductCacheInvalidator;
import com.storesaas.productservice.product.infrastructure.ProductEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductCacheReader cacheReader;
    private final ProductCacheInvalidator cacheInvalidator;
    private final ProductEventPublisher eventPublisher;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductCacheReader cacheReader,
            ProductCacheInvalidator cacheInvalidator,
            ProductEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.cacheReader = cacheReader;
        this.cacheInvalidator = cacheInvalidator;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        validateReferences(request.categoryId(), request.brandId());

        Product product = new Product();
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setCategoryId(request.categoryId());
        product.setBrandId(request.brandId());
        product.setUnitId(request.unitId());
        product.setProductTypeId(request.productTypeId());
        product.setPrimaryImageMediaId(request.primaryImageMediaId());
        product.setImageMediaIds(request.imageMediaIds());
        product.setActive(request.active() == null || request.active());

        Product saved = productRepository.save(product);
        eventPublisher.publishCreated(saved);
        return cacheReader.assembleProductResponses(List.of(saved)).getFirst();
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(UUID id) {
        return cacheReader.getProduct(TenantContext.requireBusinessId(), id);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(
            String query,
            String name,
            String sku,
            String barcode,
            UUID categoryId,
            Boolean active,
            PageRequestParams params) {
        String queryPattern = toLikePattern(query);
        String namePattern = toLikePattern(name);
        String skuPattern = toLikePattern(sku);
        String barcodePattern = toLikePattern(barcode);

        Page<Product> page = productRepository.search(
                queryPattern != null,
                queryPattern != null ? queryPattern : "",
                namePattern != null,
                namePattern != null ? namePattern : "",
                skuPattern != null,
                skuPattern != null ? skuPattern : "",
                barcodePattern != null,
                barcodePattern != null ? barcodePattern : "",
                categoryId,
                active,
                PaginationSupport.toPageable(params));

        List<ProductResponse> responses = cacheReader.assembleProductResponses(page.getContent());
        return PageResponse.of(responses, page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
        validateReferences(request.categoryId(), request.brandId());

        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setCategoryId(request.categoryId());
        product.setBrandId(request.brandId());
        product.setUnitId(request.unitId());
        product.setProductTypeId(request.productTypeId());
        product.setPrimaryImageMediaId(request.primaryImageMediaId());
        product.setImageMediaIds(request.imageMediaIds());
        if (request.active() != null) {
            product.setActive(request.active());
        }

        Product saved = productRepository.save(product);
        cacheInvalidator.evictForProductAndBarcodes(TenantContext.requireBusinessId(), saved.getId());
        eventPublisher.publishUpdated(saved);
        return cacheReader.assembleProductResponses(List.of(saved)).getFirst();
    }

    @Transactional
    public void delete(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));
        String businessId = TenantContext.requireBusinessId();
        cacheInvalidator.evictForProductAndBarcodes(businessId, product.getId());
        productRepository.delete(product);
        eventPublisher.publishDeleted(product);
    }

    private void validateReferences(UUID categoryId, UUID brandId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new BusinessException(ProductErrorCode.CATEGORY_NOT_FOUND,
                    "Category not found: " + categoryId);
        }
        if (brandId != null && !brandRepository.existsById(brandId)) {
            throw new BusinessException(ProductErrorCode.BRAND_NOT_FOUND,
                    "Brand not found: " + brandId);
        }
    }

    private static String toLikePattern(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
