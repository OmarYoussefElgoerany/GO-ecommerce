package com.go.go_ecommerce.catalog.variant.dto;

import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;
import java.time.Instant;
import java.util.List;

public record VariantResponse(
        Long id,
        Long productId,
        String sku,
        String barcode,
        String title,
        String optionSignature,
        Long priceAmount,
        Long compareAtAmount,
        String currency,
        Integer weightGrams,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        List<VariantOptionResponse> options) {

    public VariantResponse {
        options = options == null ? List.of() : List.copyOf(options);
    }

    public static VariantResponse from(ProductVariant variant, List<VariantAttributeValue> vavs) {
        List<VariantOptionResponse> options = vavs == null
                ? List.of()
                : vavs.stream().map(VariantOptionResponse::from).toList();
        return new VariantResponse(
                variant.getId(),
                variant.getProduct().getId(),
                variant.getSku(),
                variant.getBarcode(),
                variant.getTitle(),
                variant.getOptionSignature(),
                variant.getPriceAmount(),
                variant.getCompareAtAmount(),
                variant.getCurrency(),
                variant.getWeightGrams(),
                variant.isActive(),
                variant.getCreatedAt(),
                variant.getUpdatedAt(),
                options);
    }
}
