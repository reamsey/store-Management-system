package com.storesaas.sales.clients.infrastructure;

import com.storesaas.platform.web.ApiResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ProductServiceHttpClient {

    record PriceInfo(BigDecimal sellingPrice, BigDecimal costPrice, String currency, boolean active) {
    }

    record VariantInfo(UUID id, String sku, String name, boolean active, List<PriceInfo> prices) {
    }

    record ProductInfo(UUID id, String name, boolean active, List<VariantInfo> variants) {
    }

    @GetExchange("/v1/products/{id}")
    ApiResponse<ProductInfo> getProduct(@PathVariable UUID id);
}
