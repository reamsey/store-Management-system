package com.storesaas.referencedata.paymentmethod.application;

import com.storesaas.referencedata.paymentmethod.api.PaymentMethodDtos.PaymentMethodResponse;
import com.storesaas.referencedata.paymentmethod.domain.PaymentMethod;
import org.mapstruct.Mapper;

@Mapper
public interface PaymentMethodMapper {

    PaymentMethodResponse toResponse(PaymentMethod entity);
}
