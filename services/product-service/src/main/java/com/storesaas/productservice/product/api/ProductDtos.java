package com.storesaas.productservice.product.api;

import com.storesaas.platform.validation.ValidCurrency;
import com.storesaas.productservice.product.domain.BarcodeFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record CreateProductRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 2000) String description,
            @NotNull UUID categoryId,
            UUID brandId,
            UUID unitId,
            UUID productTypeId,
            UUID primaryImageMediaId,
            List<UUID> imageMediaIds,
            Boolean active) {
    }

    public record UpdateProductRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 2000) String description,
            @NotNull UUID categoryId,
            UUID brandId,
            UUID unitId,
            UUID productTypeId,
            UUID primaryImageMediaId,
            List<UUID> imageMediaIds,
            Boolean active) {
    }

    public record ProductResponse(
            UUID id,
            String businessId,
            String name,
            String description,
            UUID categoryId,
            UUID brandId,
            UUID unitId,
            UUID productTypeId,
            UUID primaryImageMediaId,
            List<UUID> imageMediaIds,
            boolean active,
            List<VariantSummaryResponse> variants,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record VariantSummaryResponse(
            UUID id,
            String sku,
            String name,
            String optionValues,
            UUID imageMediaId,
            boolean active,
            List<BarcodeResponse> barcodes,
            List<PriceResponse> prices) {
    }

    public record CreateVariantRequest(
            @NotNull UUID productId,
            @NotBlank @Size(max = 100) String sku,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 500) String optionValues,
            UUID imageMediaId,
            Boolean active) {
    }

    public record UpdateVariantRequest(
            @NotBlank @Size(max = 100) String sku,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 500) String optionValues,
            UUID imageMediaId,
            Boolean active) {
    }

    public record VariantResponse(
            UUID id,
            String businessId,
            UUID productId,
            String sku,
            String name,
            String optionValues,
            UUID imageMediaId,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record CreateBarcodeRequest(
            @NotNull UUID variantId,
            @NotBlank @Size(max = 100) String code,
            @NotNull BarcodeFormat format,
            Boolean primaryBarcode) {
    }

    public record UpdateBarcodeRequest(
            @NotBlank @Size(max = 100) String code,
            @NotNull BarcodeFormat format,
            Boolean primaryBarcode) {
    }

    public record BarcodeResponse(
            UUID id,
            String businessId,
            UUID variantId,
            String code,
            BarcodeFormat format,
            boolean primaryBarcode,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record BarcodeLookupResponse(
            UUID productId,
            String productName,
            UUID categoryId,
            UUID brandId,
            UUID unitId,
            UUID productTypeId,
            UUID variantId,
            String sku,
            String variantName,
            String barcode,
            BarcodeFormat format,
            UUID imageMediaId,
            boolean active,
            List<PriceResponse> prices) {
    }

    public record CreatePriceRequest(
            @NotNull UUID variantId,
            @NotNull @DecimalMin("0.00") BigDecimal sellingPrice,
            @NotNull @DecimalMin("0.00") BigDecimal costPrice,
            @NotBlank @ValidCurrency String currency,
            Boolean active) {
    }

    public record UpdatePriceRequest(
            @NotNull @DecimalMin("0.00") BigDecimal sellingPrice,
            @NotNull @DecimalMin("0.00") BigDecimal costPrice,
            @NotBlank @ValidCurrency String currency,
            Boolean active) {
    }

    public record PriceResponse(
            UUID id,
            String businessId,
            UUID variantId,
            BigDecimal sellingPrice,
            BigDecimal costPrice,
            String currency,
            boolean active,
            Instant createdAt,
            Instant updatedAt) {
    }
}
