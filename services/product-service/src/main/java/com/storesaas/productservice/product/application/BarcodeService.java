package com.storesaas.productservice.product.application;

import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.product.api.ProductDtos.BarcodeLookupResponse;
import com.storesaas.productservice.product.api.ProductDtos.BarcodeResponse;
import com.storesaas.productservice.product.api.ProductDtos.CreateBarcodeRequest;
import com.storesaas.productservice.product.api.ProductDtos.UpdateBarcodeRequest;
import com.storesaas.productservice.product.domain.Barcode;
import com.storesaas.productservice.product.domain.BarcodeRepository;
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
public class BarcodeService {

    private final BarcodeRepository barcodeRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ProductCacheReader cacheReader;
    private final ProductCacheInvalidator cacheInvalidator;
    private final ProductEventPublisher eventPublisher;

    public BarcodeService(
            BarcodeRepository barcodeRepository,
            ProductVariantRepository variantRepository,
            ProductRepository productRepository,
            ProductMapper productMapper,
            ProductCacheReader cacheReader,
            ProductCacheInvalidator cacheInvalidator,
            ProductEventPublisher eventPublisher) {
        this.barcodeRepository = barcodeRepository;
        this.variantRepository = variantRepository;
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.cacheReader = cacheReader;
        this.cacheInvalidator = cacheInvalidator;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public BarcodeResponse create(CreateBarcodeRequest request) {
        ProductVariant variant = findVariant(request.variantId());
        String code = request.code().trim();
        if (barcodeRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(ProductErrorCode.BARCODE_EXISTS, "Barcode already exists: " + code);
        }

        Barcode barcode = new Barcode();
        barcode.setVariantId(variant.getId());
        barcode.setCode(code);
        barcode.setFormat(request.format());
        barcode.setPrimaryBarcode(Boolean.TRUE.equals(request.primaryBarcode()));

        Barcode saved = barcodeRepository.save(barcode);
        String businessId = TenantContext.requireBusinessId();
        cacheInvalidator.evictProduct(businessId, variant.getProductId());
        cacheInvalidator.evictBarcode(businessId, saved.getCode());
        eventPublisher.publishUpdated(findProduct(variant.getProductId()));
        return productMapper.toBarcodeResponse(saved);
    }

    @Transactional(readOnly = true)
    public BarcodeResponse getById(UUID id) {
        return productMapper.toBarcodeResponse(findBarcode(id));
    }

    @Transactional(readOnly = true)
    public BarcodeLookupResponse lookupByCode(String code) {
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return cacheReader.lookupBarcode(TenantContext.requireBusinessId(), normalized);
    }

    @Transactional(readOnly = true)
    public PageResponse<BarcodeResponse> list(UUID variantId, PageRequestParams params) {
        Pageable pageable = PaginationSupport.toPageable(params);
        Page<Barcode> page = variantId != null
                ? barcodeRepository.findByVariantId(variantId, pageable)
                : barcodeRepository.findAll(pageable);
        return PaginationSupport.toPageResponse(page, productMapper::toBarcodeResponse);
    }

    @Transactional
    public BarcodeResponse update(UUID id, UpdateBarcodeRequest request) {
        Barcode barcode = findBarcode(id);
        String oldCode = barcode.getCode();
        String newCode = request.code().trim();
        if (barcodeRepository.existsByCodeIgnoreCaseAndIdNot(newCode, id)) {
            throw new BusinessException(ProductErrorCode.BARCODE_EXISTS, "Barcode already exists: " + newCode);
        }

        barcode.setCode(newCode);
        barcode.setFormat(request.format());
        if (request.primaryBarcode() != null) {
            barcode.setPrimaryBarcode(request.primaryBarcode());
        }

        Barcode saved = barcodeRepository.save(barcode);
        ProductVariant variant = findVariant(saved.getVariantId());
        String businessId = TenantContext.requireBusinessId();
        cacheInvalidator.evictProduct(businessId, variant.getProductId());
        cacheInvalidator.evictBarcode(businessId, oldCode);
        cacheInvalidator.evictBarcode(businessId, saved.getCode());
        eventPublisher.publishUpdated(findProduct(variant.getProductId()));
        return productMapper.toBarcodeResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Barcode barcode = findBarcode(id);
        ProductVariant variant = findVariant(barcode.getVariantId());
        Product product = findProduct(variant.getProductId());
        String businessId = TenantContext.requireBusinessId();
        cacheInvalidator.evictProduct(businessId, product.getId());
        cacheInvalidator.evictBarcode(businessId, barcode.getCode());
        barcodeRepository.delete(barcode);
        eventPublisher.publishUpdated(product);
    }

    private Barcode findBarcode(UUID id) {
        return barcodeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.BARCODE_NOT_FOUND));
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
