package com.storesaas.partner;

import com.storesaas.partner.common.application.PartnerMapper;
import com.storesaas.partner.common.domain.PartnerErrorCode;
import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.common.domain.PartnerType;
import com.storesaas.partner.contact.domain.ContactPersonRepository;
import com.storesaas.partner.customer.api.CustomerDtos.CustomerDto;
import com.storesaas.partner.customer.api.CustomerDtos.QuickCreateCustomerRequest;
import com.storesaas.partner.customer.api.CustomerDtos.SaveCustomerRequest;
import com.storesaas.partner.customer.application.CustomerService;
import com.storesaas.partner.customer.domain.Customer;
import com.storesaas.partner.customer.domain.CustomerRepository;
import com.storesaas.partner.events.infrastructure.PartnerEventPublisher;
import com.storesaas.partner.supplier.api.SupplierDtos.SaveSupplierRequest;
import com.storesaas.partner.supplier.api.SupplierDtos.SupplierDto;
import com.storesaas.partner.supplier.application.SupplierService;
import com.storesaas.partner.supplier.domain.Supplier;
import com.storesaas.partner.supplier.domain.SupplierRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PartnerServiceUnitTest {

    private final PartnerMapper mapper = Mappers.getMapper(PartnerMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void createsSupplierEnforcesUniqueCodeAndQuickCreatesPosCustomer() {
        SupplierRepository supplierRepository = mock(SupplierRepository.class);
        CustomerRepository customerRepository = mock(CustomerRepository.class);
        ContactPersonRepository contactRepository = mock(ContactPersonRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);

        PartnerEventPublisher eventPublisher = new PartnerEventPublisher(publisherProvider, "partner.events");
        SupplierService supplierService = new SupplierService(supplierRepository, contactRepository, mapper, eventPublisher);
        CustomerService customerService = new CustomerService(customerRepository, contactRepository, mapper, eventPublisher);

        when(supplierRepository.existsByCodeIgnoreCase("SUP-01")).thenReturn(false).thenReturn(true);
        when(supplierRepository.save(any(Supplier.class))).thenAnswer(inv -> {
            Supplier s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        try (var _ = TenantContext.openScope("biz-partner-u1")) {
            SupplierDto supplier = supplierService.create(new SaveSupplierRequest(
                    "sup-01", "Mekong Wholesale", "+85512345678", "sales@mekong.kh", "Phnom Penh", "TIN-1", null));
            assertThat(supplier.code()).isEqualTo("SUP-01");
            assertThat(supplier.status()).isEqualTo(PartnerStatus.ACTIVE);

            assertThatThrownBy(() -> supplierService.create(new SaveSupplierRequest(
                    "SUP-01", "Duplicate", null, null, null, null, null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(PartnerErrorCode.SUPPLIER_CODE_EXISTS);

            CustomerDto walkIn = customerService.quickCreate(
                    new QuickCreateCustomerRequest("Dara Walk-In", "+85512999888", null));
            assertThat(walkIn.code()).startsWith("CUST-");
            assertThat(walkIn.creditLimit()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(walkIn.currency()).isEqualTo("USD");

            when(customerRepository.existsByCodeIgnoreCase("CUST-VIP")).thenReturn(true);
            assertThatThrownBy(() -> customerService.create(new SaveCustomerRequest(
                    "cust-vip", "VIP", null, null, null, null, BigDecimal.TEN, "USD", PartnerStatus.ACTIVE)))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(PartnerErrorCode.CUSTOMER_CODE_EXISTS);

            verify(kafkaPublisher, times(2)).publish(eq("partner.events"), any());
        }
    }
}
