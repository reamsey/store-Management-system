package com.storesaas.referencedata.producttype.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.referencedata.common.domain.ReferenceDataErrorCode;
import com.storesaas.referencedata.common.infrastructure.RedisCacheConfig;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.CreateProductTypeRequest;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.ProductTypeResponse;
import com.storesaas.referencedata.producttype.api.ProductTypeDtos.UpdateProductTypeRequest;
import com.storesaas.referencedata.producttype.domain.ProductType;
import com.storesaas.referencedata.producttype.domain.ProductTypeRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProductTypeService {

    private final ProductTypeRepository productTypeRepository;
    private final ProductTypeMapper productTypeMapper;

    public ProductTypeService(ProductTypeRepository productTypeRepository, ProductTypeMapper productTypeMapper) {
        this.productTypeRepository = productTypeRepository;
        this.productTypeMapper = productTypeMapper;
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_PRODUCT_TYPES, allEntries = true)
    public ProductTypeResponse create(CreateProductTypeRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (productTypeRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(ReferenceDataErrorCode.PRODUCT_TYPE_CODE_EXISTS,
                    "Product type code already exists: " + code);
        }
        ProductType entity = new ProductType();
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        entity.setDescription(request.description());
        entity.setActive(request.active() == null || request.active());
        return productTypeMapper.toResponse(productTypeRepository.save(entity));
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = RedisCacheConfig.CACHE_PRODUCT_TYPES, key = "#activeOnly ? 'active' : 'all'")
    public List<ProductTypeResponse> list(boolean activeOnly) {
        List<ProductType> entities = activeOnly
                ? productTypeRepository.findByActiveTrueOrderByCodeAsc()
                : productTypeRepository.findAllByOrderByCodeAsc();
        return entities.stream().map(productTypeMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductTypeResponse getById(UUID id) {
        return productTypeMapper.toResponse(findEntity(id));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_PRODUCT_TYPES, allEntries = true)
    public ProductTypeResponse update(UUID id, UpdateProductTypeRequest request) {
        ProductType entity = findEntity(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (productTypeRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(ReferenceDataErrorCode.PRODUCT_TYPE_CODE_EXISTS,
                    "Product type code already exists: " + code);
        }
        entity.setCode(code);
        entity.setNameEn(request.nameEn().trim());
        entity.setNameKm(request.nameKm().trim());
        entity.setDescription(request.description());
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        return productTypeMapper.toResponse(productTypeRepository.save(entity));
    }

    @Transactional
    @CacheEvict(cacheNames = RedisCacheConfig.CACHE_PRODUCT_TYPES, allEntries = true)
    public void delete(UUID id) {
        productTypeRepository.delete(findEntity(id));
    }

    private ProductType findEntity(UUID id) {
        return productTypeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ReferenceDataErrorCode.PRODUCT_TYPE_NOT_FOUND));
    }
}
