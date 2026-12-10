package com.storesaas.productservice.category.application;

import com.storesaas.productservice.category.api.CategoryDtos.CategoryResponse;
import com.storesaas.productservice.category.domain.Category;
import org.mapstruct.Mapper;

@Mapper
public interface CategoryMapper {

    CategoryResponse toResponse(Category entity);
}
