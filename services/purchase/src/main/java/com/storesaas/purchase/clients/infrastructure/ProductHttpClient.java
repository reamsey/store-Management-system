package com.storesaas.purchase.clients.infrastructure;

import com.storesaas.platform.web.ApiResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

import java.util.UUID;

public interface ProductHttpClient {

    record ProductSummary(UUID id, String name, boolean active) {
    }

    @GetExchange("/v1/products/{id}")
    ApiResponse<ProductSummary> getProduct(@PathVariable UUID id);
}
