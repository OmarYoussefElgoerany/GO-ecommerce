package com.go.go_ecommerce.catalog.media.dto;

import java.time.Instant;

public record MediaResponse(
        Long id, Long productId, Long variantId, String url, String altText, int position, Instant createdAt) {}
