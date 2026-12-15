package com.go.go_ecommerce.catalog.category.dto;

import com.go.go_ecommerce.catalog.entity.Category;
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
        Instant updatedAt) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getParent() != null ? category.getParent().getId() : null,
                category.getSlug(),
                category.getName(),
                category.getNameAr(),
                category.getDescription(),
                category.getPosition(),
                category.isActive(),
                category.getCreatedAt(),
                category.getUpdatedAt());
    }
}
