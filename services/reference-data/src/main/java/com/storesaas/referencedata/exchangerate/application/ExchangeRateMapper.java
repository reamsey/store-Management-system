package com.storesaas.referencedata.exchangerate.application;

import com.storesaas.referencedata.exchangerate.api.ExchangeRateDtos.ExchangeRateResponse;
import com.storesaas.referencedata.exchangerate.domain.ExchangeRate;
import org.mapstruct.Mapper;

@Mapper
public interface ExchangeRateMapper {

    ExchangeRateResponse toResponse(ExchangeRate entity);
}
