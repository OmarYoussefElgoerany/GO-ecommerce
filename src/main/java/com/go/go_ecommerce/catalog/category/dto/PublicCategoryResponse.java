package com.go.go_ecommerce.catalog.category.dto;

import com.go.go_ecommerce.catalog.entity.Category;

public record PublicCategoryResponse(
        Long id, Long parentId, String slug, String name, String nameAr, String description, int position) {

    public static PublicCategoryResponse from(Category category) {
        return new PublicCategoryResponse(
                category.getId(),
                category.getParent() != null ? category.getParent().getId() : null,
                category.getSlug(),
                category.getName(),
                category.getNameAr(),
                category.getDescription(),
                category.getPosition());
    }
}
