package com.storesaas.partner.common.application;

import com.storesaas.partner.contact.api.ContactDtos.ContactPersonDto;
import com.storesaas.partner.contact.domain.ContactPerson;
import com.storesaas.partner.customer.api.CustomerDtos.CustomerDto;
import com.storesaas.partner.customer.domain.Customer;
import com.storesaas.partner.supplier.api.SupplierDtos.SupplierDto;
import com.storesaas.partner.supplier.domain.Supplier;
import org.mapstruct.Mapper;

@Mapper
public interface PartnerMapper {

    SupplierDto toSupplierDto(Supplier entity);

    CustomerDto toCustomerDto(Customer entity);

    ContactPersonDto toContactDto(ContactPerson entity);
}
