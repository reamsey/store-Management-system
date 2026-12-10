package com.storesaas.partner.supplier.application;

import com.storesaas.partner.common.application.PaginationSupport;
import com.storesaas.partner.common.application.PartnerMapper;
import com.storesaas.partner.common.domain.PartnerErrorCode;
import com.storesaas.partner.common.domain.PartnerStatus;
import com.storesaas.partner.common.domain.PartnerType;
import com.storesaas.partner.contact.api.ContactDtos.ContactPersonDto;
import com.storesaas.partner.contact.api.ContactDtos.SaveContactPersonRequest;
import com.storesaas.partner.contact.domain.ContactPerson;
import com.storesaas.partner.contact.domain.ContactPersonRepository;
import com.storesaas.partner.events.infrastructure.PartnerEventPublisher;
import com.storesaas.partner.supplier.api.SupplierDtos.SaveSupplierRequest;
import com.storesaas.partner.supplier.api.SupplierDtos.SupplierDto;
import com.storesaas.partner.supplier.domain.Supplier;
import com.storesaas.partner.supplier.domain.SupplierRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ContactPersonRepository contactPersonRepository;
    private final PartnerMapper mapper;
    private final PartnerEventPublisher eventPublisher;

    public SupplierService(
            SupplierRepository supplierRepository,
            ContactPersonRepository contactPersonRepository,
            PartnerMapper mapper,
            PartnerEventPublisher eventPublisher) {
        this.supplierRepository = supplierRepository;
        this.contactPersonRepository = contactPersonRepository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierDto> search(PartnerStatus status, String query, PageRequestParams params) {
        boolean hasQuery = query != null && !query.isBlank();
        String pattern = hasQuery ? "%" + query.trim().toLowerCase(Locale.ROOT) + "%" : "";
        Page<Supplier> page = supplierRepository.search(status, hasQuery, pattern, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, mapper::toSupplierDto);
    }

    @Transactional(readOnly = true)
    public SupplierDto get(UUID id) {
        return mapper.toSupplierDto(requireSupplier(id));
    }

    @Transactional
    public SupplierDto create(SaveSupplierRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (supplierRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(PartnerErrorCode.SUPPLIER_CODE_EXISTS, "Supplier code exists: " + code);
        }
        Supplier supplier = new Supplier();
        supplier.setBusinessId(TenantContext.requireBusinessId());
        applyRequest(supplier, request, code);
        Supplier saved = supplierRepository.save(supplier);
        eventPublisher.publishCreated(
                saved.getBusinessId(), saved.getId(), PartnerType.SUPPLIER,
                saved.getCode(), saved.getName(), saved.getPhone(), saved.getEmail(), saved.getStatus());
        return mapper.toSupplierDto(saved);
    }

    @Transactional
    public SupplierDto update(UUID id, SaveSupplierRequest request) {
        Supplier supplier = requireSupplier(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (!supplier.getCode().equalsIgnoreCase(code) && supplierRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(PartnerErrorCode.SUPPLIER_CODE_EXISTS, "Supplier code exists: " + code);
        }
        applyRequest(supplier, request, code);
        Supplier saved = supplierRepository.save(supplier);
        eventPublisher.publishUpdated(
                saved.getBusinessId(), saved.getId(), PartnerType.SUPPLIER,
                saved.getCode(), saved.getName(), saved.getPhone(), saved.getEmail(), saved.getStatus());
        return mapper.toSupplierDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ContactPersonDto> listContacts(UUID supplierId) {
        requireSupplier(supplierId);
        return contactPersonRepository.findByPartner(PartnerType.SUPPLIER, supplierId).stream()
                .map(mapper::toContactDto)
                .toList();
    }

    @Transactional
    public ContactPersonDto addContact(UUID supplierId, SaveContactPersonRequest request) {
        Supplier supplier = requireSupplier(supplierId);
        ContactPerson contact = new ContactPerson();
        contact.setBusinessId(supplier.getBusinessId());
        contact.setPartnerType(PartnerType.SUPPLIER);
        contact.setPartnerId(supplier.getId());
        contact.setName(request.name().trim());
        contact.setRoleTitle(trimToNull(request.roleTitle()));
        contact.setPhone(trimToNull(request.phone()));
        contact.setEmail(trimToNull(request.email()));
        contact.setPrimaryContact(request.primaryContact());
        return mapper.toContactDto(contactPersonRepository.save(contact));
    }

    private Supplier requireSupplier(UUID id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new BusinessException(PartnerErrorCode.SUPPLIER_NOT_FOUND));
    }

    private void applyRequest(Supplier supplier, SaveSupplierRequest request, String code) {
        supplier.setCode(code);
        supplier.setName(request.name().trim());
        supplier.setPhone(trimToNull(request.phone()));
        supplier.setEmail(trimToNull(request.email()));
        supplier.setAddress(trimToNull(request.address()));
        supplier.setTaxId(trimToNull(request.taxId()));
        supplier.setStatus(request.status() == null ? PartnerStatus.ACTIVE : request.status());
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
