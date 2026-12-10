package com.storesaas.business.settings.application;

import com.storesaas.business.settings.api.BusinessSettingsDtos.BusinessSettingsResponse;
import com.storesaas.business.settings.domain.BusinessSettings;
import org.mapstruct.Mapper;

@Mapper
public interface BusinessSettingsMapper {

    BusinessSettingsResponse toResponse(BusinessSettings entity);
}
