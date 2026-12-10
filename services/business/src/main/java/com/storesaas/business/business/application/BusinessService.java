package com.storesaas.business.business.application;

import com.storesaas.business.branch.application.BranchMapper;
import com.storesaas.business.branch.domain.Branch;
import com.storesaas.business.branch.domain.BranchRepository;
import com.storesaas.business.branch.domain.BranchStatus;
import com.storesaas.business.business.api.BusinessDtos.BusinessRegistrationResponse;
import com.storesaas.business.business.api.BusinessDtos.BusinessResponse;
import com.storesaas.business.business.api.BusinessDtos.RegisterBusinessRequest;
import com.storesaas.business.business.api.BusinessDtos.UpdateBusinessRequest;
import com.storesaas.business.business.domain.Business;
import com.storesaas.business.business.domain.BusinessRepository;
import com.storesaas.business.business.domain.BusinessStatus;
import com.storesaas.business.business.infrastructure.BusinessEventPublisher;
import com.storesaas.business.common.application.PaginationSupport;
import com.storesaas.business.common.domain.BusinessErrorCode;
import com.storesaas.business.settings.application.BusinessSettingsMapper;
import com.storesaas.business.settings.domain.BusinessSettings;
import com.storesaas.business.settings.domain.BusinessSettingsRepository;
import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Service
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final BranchRepository branchRepository;
    private final BusinessSettingsRepository settingsRepository;
    private final BusinessMapper businessMapper;
    private final BranchMapper branchMapper;
    private final BusinessSettingsMapper settingsMapper;
    private final BusinessEventPublisher eventPublisher;

    public BusinessService(
            BusinessRepository businessRepository,
            BranchRepository branchRepository,
            BusinessSettingsRepository settingsRepository,
            BusinessMapper businessMapper,
            BranchMapper branchMapper,
            BusinessSettingsMapper settingsMapper,
            BusinessEventPublisher eventPublisher) {
        this.businessRepository = businessRepository;
        this.branchRepository = branchRepository;
        this.settingsRepository = settingsRepository;
        this.businessMapper = businessMapper;
        this.branchMapper = branchMapper;
        this.settingsMapper = settingsMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public BusinessRegistrationResponse register(RegisterBusinessRequest request) {
        String email = request.ownerEmail().trim().toLowerCase(Locale.ROOT);
        if (businessRepository.existsByOwnerEmailIgnoreCase(email)) {
            throw new BusinessException(BusinessErrorCode.BUSINESS_EMAIL_EXISTS,
                    "Owner email is already registered: " + email);
        }

        String tenantId = UUID.randomUUID().toString();
        String currency = (request.defaultCurrency() == null || request.defaultCurrency().isBlank())
                ? PlatformConstants.CURRENCY_USD
                : request.defaultCurrency().trim().toUpperCase(Locale.ROOT);

        Business business = new Business();
        business.setBusinessId(tenantId);
        business.setName(request.businessName().trim());
        business.setTaxId(trimToNull(request.taxId()));
        business.setDefaultCurrency(currency);
        business.setStatus(BusinessStatus.TRIAL);
        business.setOwnerName(request.ownerName().trim());
        business.setOwnerEmail(email);
        business.setPhone(trimToNull(request.phone()));
        Business savedBusiness = businessRepository.save(business);

        Branch savedBranch;
        BusinessSettings savedSettings;
        try (var _ = TenantContext.openScope(tenantId)) {
            Branch branch = new Branch();
            branch.setCode((request.initialBranchCode() == null || request.initialBranchCode().isBlank())
                    ? "HQ"
                    : request.initialBranchCode().trim().toUpperCase(Locale.ROOT));
            branch.setName((request.initialBranchName() == null || request.initialBranchName().isBlank())
                    ? "Main Branch"
                    : request.initialBranchName().trim());
            branch.setAddress(trimToNull(request.initialBranchAddress()));
            branch.setPhone(trimToNull(request.phone()));
            branch.setHeadquarters(true);
            branch.setStatus(BranchStatus.ACTIVE);
            savedBranch = branchRepository.save(branch);

            BusinessSettings settings = new BusinessSettings();
            settings.setReceiptFooter("Thank you for your business!");
            settings.setTaxRate(BigDecimal.ZERO);
            settings.setLowStockDefaultThreshold(10);
            settings.setAllowNegativeStock(false);
            savedSettings = settingsRepository.save(settings);
        }

        eventPublisher.publishBusinessCreated(savedBusiness, savedBranch.getId());
        eventPublisher.publishBranchCreated(savedBranch);

        return new BusinessRegistrationResponse(
                businessMapper.toResponse(savedBusiness),
                branchMapper.toResponse(savedBranch),
                settingsMapper.toResponse(savedSettings));
    }

    @Transactional(readOnly = true)
    public BusinessResponse getCurrent() {
        return businessMapper.toResponse(findByBusinessId(TenantContext.requireBusinessId()));
    }

    @Transactional
    public BusinessResponse updateCurrent(UpdateBusinessRequest request) {
        Business business = findByBusinessId(TenantContext.requireBusinessId());
        business.setName(request.name().trim());
        business.setLogoMediaId(request.logoMediaId());
        business.setTaxId(trimToNull(request.taxId()));
        business.setDefaultCurrency(request.defaultCurrency().trim().toUpperCase(Locale.ROOT));
        business.setOwnerName(request.ownerName().trim());
        business.setOwnerEmail(request.ownerEmail().trim().toLowerCase(Locale.ROOT));
        business.setPhone(trimToNull(request.phone()));
        return businessMapper.toResponse(businessRepository.save(business));
    }

    @Transactional(readOnly = true)
    public PageResponse<BusinessResponse> listAll(BusinessStatus status, PageRequestParams params) {
        Pageable pageable = PaginationSupport.toPageable(params);
        Page<Business> page = status != null
                ? businessRepository.findByStatus(status, pageable)
                : businessRepository.findAll(pageable);
        return PaginationSupport.toPageResponse(page, businessMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BusinessResponse getByIdAdmin(UUID id) {
        return businessMapper.toResponse(findById(id));
    }

    @Transactional
    public BusinessResponse suspend(UUID id) {
        Business business = findById(id);
        if (business.getStatus() == BusinessStatus.SUSPENDED) {
            throw new BusinessException(BusinessErrorCode.BUSINESS_ALREADY_SUSPENDED);
        }
        business.setStatus(BusinessStatus.SUSPENDED);
        Business saved = businessRepository.save(business);
        eventPublisher.publishBusinessSuspended(saved);
        return businessMapper.toResponse(saved);
    }

    @Transactional
    public BusinessResponse activate(UUID id) {
        Business business = findById(id);
        if (business.getStatus() == BusinessStatus.ACTIVE) {
            throw new BusinessException(BusinessErrorCode.BUSINESS_ALREADY_ACTIVE);
        }
        business.setStatus(BusinessStatus.ACTIVE);
        Business saved = businessRepository.save(business);
        eventPublisher.publishBusinessActivated(saved);
        return businessMapper.toResponse(saved);
    }

    private Business findByBusinessId(String businessId) {
        return businessRepository.findByBusinessId(businessId)
                .orElseThrow(() -> new BusinessException(BusinessErrorCode.BUSINESS_NOT_FOUND));
    }

    private Business findById(UUID id) {
        return businessRepository.findById(id)
                .orElseThrow(() -> new BusinessException(BusinessErrorCode.BUSINESS_NOT_FOUND));
    }

    private static String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
