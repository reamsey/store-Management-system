package com.storesaas.payment.payment.application;

import com.storesaas.payment.payment.api.PaymentDtos.PaymentDto;
import com.storesaas.payment.payment.api.PaymentDtos.RefundDto;
import com.storesaas.payment.payment.api.PaymentDtos.SupplierPaymentDto;
import com.storesaas.payment.payment.domain.Payment;
import com.storesaas.payment.payment.domain.Refund;
import com.storesaas.payment.payment.domain.SupplierPayment;
import org.mapstruct.Mapper;

@Mapper
public interface PaymentMapper {

    PaymentDto toPaymentDto(Payment entity);

    RefundDto toRefundDto(Refund entity);

    SupplierPaymentDto toSupplierPaymentDto(SupplierPayment entity);
}
