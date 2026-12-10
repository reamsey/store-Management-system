package com.storesaas.referencedata.currency.application;

import com.storesaas.referencedata.currency.api.CurrencyDtos.CurrencyResponse;
import com.storesaas.referencedata.currency.domain.Currency;
import org.mapstruct.Mapper;

@Mapper
public interface CurrencyMapper {

    CurrencyResponse toResponse(Currency entity);
}
