package com.storesaas.subscription.subscription.application;

import com.storesaas.subscription.plan.application.PlanMapper;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.InvoiceDto;
import com.storesaas.subscription.subscription.api.SubscriptionDtos.SubscriptionDto;
import com.storesaas.subscription.subscription.domain.Subscription;
import com.storesaas.subscription.subscription.domain.SubscriptionInvoice;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(uses = PlanMapper.class)
public interface SubscriptionMapper {

    @Mapping(target = "invoices", expression = "java(mapInvoices(invoices))")
    SubscriptionDto toDto(Subscription entity, List<SubscriptionInvoice> invoices);

    InvoiceDto toInvoiceDto(SubscriptionInvoice entity);

    default List<InvoiceDto> mapInvoices(List<SubscriptionInvoice> invoices) {
        if (invoices == null || invoices.isEmpty()) {
            return List.of();
        }
        return invoices.stream().map(this::toInvoiceDto).toList();
    }
}
