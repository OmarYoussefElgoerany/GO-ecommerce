package com.go.go_ecommerce.catalog.product.dto;

import com.go.go_ecommerce.catalog.entity.ProductStatus;
import java.time.Instant;

public record ProductAdminSummaryResponse(
        Long id,
        String slug,
        String title,
        String titleAr,
        ProductStatus status,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt) {}
