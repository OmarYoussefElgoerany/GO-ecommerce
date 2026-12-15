package com.go.go_ecommerce.catalog.category.dto;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Slug is required")
        @Size(max = 120, message = "Slug must not exceed 120 characters")
        @Pattern(regexp = CatalogConstraints.SLUG_REGEX, message = "Slug " + CatalogConstraints.SLUG_MESSAGE)
        String slug,

        @NotBlank(message = "Name is required")
        @Size(max = 200, message = "Name must not exceed 200 characters")
        String name,

        @Size(max = 200, message = "Arabic name must not exceed 200 characters")
        String nameAr,

        @Size(max = 4000, message = "Description must not exceed 4000 characters")
        String description,

        @Positive(message = "Parent ID must be positive")
        Long parentId,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position,

        Boolean active) {

    public boolean isActive() {
        return active == null || active;
    }
}
