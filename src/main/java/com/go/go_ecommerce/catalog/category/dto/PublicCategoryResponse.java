package com.go.go_ecommerce.catalog.category.dto;

public record PublicCategoryResponse(
        Long id, Long parentId, String slug, String name, String nameAr, String description, int position) {}
