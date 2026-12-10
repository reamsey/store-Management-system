package com.storesaas.business.business.application;

import com.storesaas.business.business.api.BusinessDtos.BusinessResponse;
import com.storesaas.business.business.domain.Business;
import org.mapstruct.Mapper;

@Mapper
public interface BusinessMapper {

    BusinessResponse toResponse(Business entity);
}
