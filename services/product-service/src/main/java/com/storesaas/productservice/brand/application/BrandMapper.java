package com.storesaas.productservice.brand.application;

import com.storesaas.productservice.brand.api.BrandDtos.BrandResponse;
import com.storesaas.productservice.brand.domain.Brand;
import org.mapstruct.Mapper;

@Mapper
public interface BrandMapper {

    BrandResponse toResponse(Brand entity);
}
