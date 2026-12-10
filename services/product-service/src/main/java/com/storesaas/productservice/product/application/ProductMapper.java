package com.storesaas.productservice.product.application;

import com.storesaas.productservice.product.api.ProductDtos.BarcodeResponse;
import com.storesaas.productservice.product.api.ProductDtos.PriceResponse;
import com.storesaas.productservice.product.api.ProductDtos.ProductResponse;
import com.storesaas.productservice.product.api.ProductDtos.VariantResponse;
import com.storesaas.productservice.product.api.ProductDtos.VariantSummaryResponse;
import com.storesaas.productservice.product.domain.Barcode;
import com.storesaas.productservice.product.domain.Price;
import com.storesaas.productservice.product.domain.Product;
import com.storesaas.productservice.product.domain.ProductVariant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper
public interface ProductMapper {

    @Mapping(target = "variants", source = "variants")
    ProductResponse toProductResponse(Product product, List<VariantSummaryResponse> variants);

    VariantResponse toVariantResponse(ProductVariant variant);

    BarcodeResponse toBarcodeResponse(Barcode barcode);

    PriceResponse toPriceResponse(Price price);

    default VariantSummaryResponse toVariantSummary(
            ProductVariant variant,
            List<Barcode> barcodes,
            List<Price> prices) {
        return new VariantSummaryResponse(
                variant.getId(),
                variant.getSku(),
                variant.getName(),
                variant.getOptionValues(),
                variant.getImageMediaId(),
                variant.isActive(),
                barcodes.stream().map(this::toBarcodeResponse).toList(),
                prices.stream().map(this::toPriceResponse).toList());
    }
}
