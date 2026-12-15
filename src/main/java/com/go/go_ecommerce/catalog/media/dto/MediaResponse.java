package com.go.go_ecommerce.catalog.media.dto;

import com.go.go_ecommerce.catalog.entity.ProductMedia;
import java.time.Instant;

public record MediaResponse(
        Long id, Long productId, Long variantId, String url, String altText, int position, Instant createdAt) {

    public static MediaResponse from(ProductMedia media) {
        return new MediaResponse(
                media.getId(),
                media.getProduct().getId(),
                media.getVariant() != null ? media.getVariant().getId() : null,
                media.getUrl(),
                media.getAltText(),
                media.getPosition(),
                media.getCreatedAt());
    }
}
