package com.storesaas.productservice.brand.application;

import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import com.storesaas.productservice.brand.api.BrandDtos.BrandResponse;
import com.storesaas.productservice.brand.api.BrandDtos.CreateBrandRequest;
import com.storesaas.productservice.brand.api.BrandDtos.UpdateBrandRequest;
import com.storesaas.productservice.brand.domain.Brand;
import com.storesaas.productservice.brand.domain.BrandRepository;
import com.storesaas.productservice.product.application.PaginationSupport;
import com.storesaas.productservice.product.domain.ProductErrorCode;
import com.storesaas.productservice.product.domain.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BrandService {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final BrandMapper brandMapper;

    public BrandService(
            BrandRepository brandRepository,
            ProductRepository productRepository,
            BrandMapper brandMapper) {
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.brandMapper = brandMapper;
    }

    @Transactional
    public BrandResponse create(CreateBrandRequest request) {
        String name = request.name().trim();
        if (brandRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException(ProductErrorCode.BRAND_NAME_EXISTS,
                    "Brand name already exists: " + name);
        }

        Brand brand = new Brand();
        brand.setName(name);
        brand.setDescription(request.description());
        brand.setLogoMediaId(request.logoMediaId());
        brand.setActive(request.active() == null || request.active());

        return brandMapper.toResponse(brandRepository.save(brand));
    }

    @Transactional(readOnly = true)
    public BrandResponse getById(UUID id) {
        return brandMapper.toResponse(findBrand(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<BrandResponse> list(PageRequestParams params) {
        Page<Brand> page = brandRepository.findAll(PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, brandMapper::toResponse);
    }

    @Transactional
    public BrandResponse update(UUID id, UpdateBrandRequest request) {
        Brand brand = findBrand(id);
        String name = request.name().trim();
        if (brandRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessException(ProductErrorCode.BRAND_NAME_EXISTS,
                    "Brand name already exists: " + name);
        }

        brand.setName(name);
        brand.setDescription(request.description());
        brand.setLogoMediaId(request.logoMediaId());
        if (request.active() != null) {
            brand.setActive(request.active());
        }

        return brandMapper.toResponse(brandRepository.save(brand));
    }

    @Transactional
    public void delete(UUID id) {
        Brand brand = findBrand(id);
        if (productRepository.existsByBrandId(id)) {
            throw new BusinessException(ProductErrorCode.BRAND_IN_USE,
                    "Cannot delete brand referenced by products");
        }
        brandRepository.delete(brand);
    }

    private Brand findBrand(UUID id) {
        return brandRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ProductErrorCode.BRAND_NOT_FOUND));
    }
}
