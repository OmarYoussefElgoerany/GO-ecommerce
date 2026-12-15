package com.go.go_ecommerce.catalog.storefront.dto;

import java.time.Instant;
import java.util.List;

public record ProductSummaryResponse(
        Long id,
        String slug,
        String title,
        String titleAr,
        String thumbnailUrl,
        String thumbnailAlt,
        Long minPriceAmount,
        Long maxPriceAmount,
        Long compareAtAmount,
        String currency,
        List<CategoryRef> categories,
        Instant publishedAt) {

    public ProductSummaryResponse {
        categories = categories == null ? List.of() : List.copyOf(categories);
    }

    public record CategoryRef(String slug, String name) {}
}
