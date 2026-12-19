package com.storesaas.business.settings.application;

import com.storesaas.business.common.domain.BusinessErrorCode;
import com.storesaas.business.settings.api.BusinessSettingsDtos.BusinessSettingsResponse;
import com.storesaas.business.settings.api.BusinessSettingsDtos.UpdateBusinessSettingsRequest;
import com.storesaas.business.settings.domain.BusinessSettings;
import com.storesaas.business.settings.domain.BusinessSettingsRepository;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusinessSettingsService {

    private final BusinessSettingsRepository settingsRepository;
    private final BusinessSettingsMapper settingsMapper;

    public BusinessSettingsService(
            BusinessSettingsRepository settingsRepository,
            BusinessSettingsMapper settingsMapper) {
        this.settingsRepository = settingsRepository;
        this.settingsMapper = settingsMapper;
    }

    @Transactional
    public BusinessSettingsResponse getCurrent() {
        return settingsMapper.toResponse(findOrCreateCurrent());
    }

    @Transactional
    public BusinessSettingsResponse updateCurrent(UpdateBusinessSettingsRequest request) {
        BusinessSettings settings = findOrCreateCurrent();
        settings.setReceiptFooter(request.receiptFooter());
        settings.setTaxRate(request.taxRate());
        settings.setLowStockDefaultThreshold(request.lowStockDefaultThreshold());
        settings.setAllowNegativeStock(request.allowNegativeStock());
        return settingsMapper.toResponse(settingsRepository.save(settings));
    }

    private BusinessSettings findOrCreateCurrent() {
        String businessId = TenantContext.requireBusinessId();
        return settingsRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    BusinessSettings defaults = new BusinessSettings();
                    defaults.setBusinessId(businessId);
                    defaults.setAllowNegativeStock(false);
                    return settingsRepository.save(defaults);
                });
    }
}
