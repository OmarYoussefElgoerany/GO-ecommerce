package com.go.go_ecommerce.catalog.category.dto;

import java.time.Instant;

public record CategoryResponse(
        Long id,
        Long parentId,
        String slug,
        String name,
        String nameAr,
        String description,
        int position,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {}
