package com.storesaas.partner.customer.application;

import com.storesaas.partner.common.application.PaginationSupport;
import com.storesaas.partner.common.application.PartnerMapper;
import com.storesaas.partner.common.domain.PartnerErrorCode;
import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.common.domain.PartnerType;
import com.storesaas.partner.contact.api.ContactDtos.ContactPersonDto;
import com.storesaas.partner.contact.api.ContactDtos.SaveContactPersonRequest;
import com.storesaas.partner.contact.domain.ContactPerson;
import com.storesaas.partner.contact.domain.ContactPersonRepository;
import com.storesaas.partner.customer.api.CustomerDtos.CustomerDto;
import com.storesaas.partner.customer.api.CustomerDtos.QuickCreateCustomerRequest;
import com.storesaas.partner.customer.api.CustomerDtos.SaveCustomerRequest;
import com.storesaas.partner.customer.domain.Customer;
import com.storesaas.partner.customer.domain.CustomerRepository;
import com.storesaas.partner.events.infrastructure.PartnerEventPublisher;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final ContactPersonRepository contactPersonRepository;
    private final PartnerMapper mapper;
    private final PartnerEventPublisher eventPublisher;

    public CustomerService(
            CustomerRepository customerRepository,
            ContactPersonRepository contactPersonRepository,
            PartnerMapper mapper,
            PartnerEventPublisher eventPublisher) {
        this.customerRepository = customerRepository;
        this.contactPersonRepository = contactPersonRepository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerDto> search(PartnerStatus status, String query, PageRequestParams params) {
        boolean hasQuery = query != null && !query.isBlank();
        String pattern = hasQuery ? "%" + query.trim().toLowerCase(Locale.ROOT) + "%" : "";
        Page<Customer> page = customerRepository.search(status, hasQuery, pattern, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toCustomerDto);
    }

    @Transactional(readOnly = true)
    public CustomerDto get(UUID id) {
        return mapper.toCustomerDto(requireCustomer(id));
    }

    @Transactional
    public CustomerDto create(SaveCustomerRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (customerRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(PartnerErrorCode.CUSTOMER_CODE_EXISTS, "Customer code exists: " + code);
        }
        Customer customer = new Customer();
        customer.setBusinessId(TenantContext.requireBusinessId());
        applyRequest(customer, request, code);
        Customer saved = customerRepository.save(customer);
        eventPublisher.publishCreated(
                saved.getBusinessId(), saved.getId(), PartnerType.CUSTOMER,
                saved.getCode(), saved.getName(), saved.getPhone(), saved.getEmail(), saved.getStatus());
        return mapper.toCustomerDto(saved);
    }

    @Transactional
    public CustomerDto quickCreate(QuickCreateCustomerRequest request) {
        String code = "CUST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        Customer customer = new Customer();
        customer.setBusinessId(TenantContext.requireBusinessId());
        customer.setCode(code);
        customer.setName(request.name().trim());
        customer.setPhone(trimToNull(request.phone()));
        customer.setEmail(trimToNull(request.email()));
        customer.setCreditLimit(BigDecimal.ZERO);
        customer.setCurrency("USD");
        customer.setStatus(PartnerStatus.ACTIVE);
        Customer saved = customerRepository.save(customer);
        eventPublisher.publishCreated(
                saved.getBusinessId(), saved.getId(), PartnerType.CUSTOMER,
                saved.getCode(), saved.getName(), saved.getPhone(), saved.getEmail(), saved.getStatus());
        return mapper.toCustomerDto(saved);
    }

    @Transactional
    public CustomerDto update(UUID id, SaveCustomerRequest request) {
        Customer customer = requireCustomer(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (!customer.getCode().equalsIgnoreCase(code) && customerRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(PartnerErrorCode.CUSTOMER_CODE_EXISTS, "Customer code exists: " + code);
        }
        applyRequest(customer, request, code);
        Customer saved = customerRepository.save(customer);
        eventPublisher.publishUpdated(
                saved.getBusinessId(), saved.getId(), PartnerType.CUSTOMER,
                saved.getCode(), saved.getName(), saved.getPhone(), saved.getEmail(), saved.getStatus());
        return mapper.toCustomerDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ContactPersonDto> listContacts(UUID customerId) {
        requireCustomer(customerId);
        return contactPersonRepository.findByPartner(PartnerType.CUSTOMER, customerId).stream()
                .map(mapper::toContactDto)
                .toList();
    }

    @Transactional
    public ContactPersonDto addContact(UUID customerId, SaveContactPersonRequest request) {
        Customer customer = requireCustomer(customerId);
        ContactPerson contact = new ContactPerson();
        contact.setBusinessId(customer.getBusinessId());
        contact.setPartnerType(PartnerType.CUSTOMER);
        contact.setPartnerId(customer.getId());
        contact.setName(request.name().trim());
        contact.setRoleTitle(trimToNull(request.roleTitle()));
        contact.setPhone(trimToNull(request.phone()));
        contact.setEmail(trimToNull(request.email()));
        contact.setPrimaryContact(request.primaryContact());
        return mapper.toContactDto(contactPersonRepository.save(contact));
    }

    private Customer requireCustomer(UUID id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new BusinessException(PartnerErrorCode.CUSTOMER_NOT_FOUND));
    }

    private void applyRequest(Customer customer, SaveCustomerRequest request, String code) {
        customer.setCode(code);
        customer.setName(request.name().trim());
        customer.setPhone(trimToNull(request.phone()));
        customer.setEmail(trimToNull(request.email()));
        customer.setAddress(trimToNull(request.address()));
        customer.setTaxId(trimToNull(request.taxId()));
        customer.setCreditLimit(request.creditLimit() == null ? BigDecimal.ZERO : request.creditLimit());
        customer.setCurrency(request.currency() == null || request.currency().isBlank()
                ? "USD" : request.currency().trim().toUpperCase(Locale.ROOT));
        customer.setStatus(request.status() == null ? PartnerStatus.ACTIVE : request.status());
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
