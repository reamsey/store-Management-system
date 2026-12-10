package com.storesaas.referencedata.unit.application;

import com.storesaas.referencedata.unit.api.UnitDtos.UnitResponse;
import com.storesaas.referencedata.unit.domain.Unit;
import org.mapstruct.Mapper;

@Mapper
public interface UnitMapper {

    UnitResponse toResponse(Unit entity);
}
