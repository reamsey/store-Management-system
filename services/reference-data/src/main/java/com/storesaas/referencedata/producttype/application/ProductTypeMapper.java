package com.storesaas.referencedata.producttype.application;

import com.storesaas.referencedata.producttype.api.ProductTypeDtos.ProductTypeResponse;
import com.storesaas.referencedata.producttype.domain.ProductType;
import org.mapstruct.Mapper;

@Mapper
public interface ProductTypeMapper {

    ProductTypeResponse toResponse(ProductType entity);
}
