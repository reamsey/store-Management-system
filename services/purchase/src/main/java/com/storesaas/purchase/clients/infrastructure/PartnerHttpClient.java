package com.storesaas.purchase.clients.infrastructure;

import com.storesaas.platform.web.ApiResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

import java.util.UUID;

public interface PartnerHttpClient {

    record SupplierSummary(UUID id, String code, String name, String status) {
    }

    @GetExchange("/v1/partners/suppliers/{id}")
    ApiResponse<SupplierSummary> getSupplier(@PathVariable UUID id);
}
