package com.go.go_ecommerce.catalog.variant.dto;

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
}
