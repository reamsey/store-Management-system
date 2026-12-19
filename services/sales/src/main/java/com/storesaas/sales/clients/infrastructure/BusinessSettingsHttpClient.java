package com.storesaas.sales.clients.infrastructure;

import com.storesaas.platform.web.ApiResponse;
import org.springframework.web.service.annotation.GetExchange;

public interface BusinessSettingsHttpClient {

    record BusinessSettingsInfo(boolean allowNegativeStock) {
    }

    @GetExchange("/v1/business-settings")
    ApiResponse<BusinessSettingsInfo> getCurrentSettings();
}
