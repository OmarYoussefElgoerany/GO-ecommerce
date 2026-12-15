package com.go.go_ecommerce.catalog.product.dto;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public record CreateProductRequest(
        @NotBlank(message = "Slug is required")
        @Size(max = 160, message = "Slug must not exceed 160 characters")
        @Pattern(regexp = CatalogConstraints.SLUG_REGEX, message = "Slug " + CatalogConstraints.SLUG_MESSAGE)
        String slug,

        @NotBlank(message = "Title is required")
        @Size(max = 250, message = "Title must not exceed 250 characters")
        String title,

        @Size(max = 250, message = "Arabic title must not exceed 250 characters")
        String titleAr,

        @Size(max = 10000, message = "Description must not exceed 10000 characters")
        String description,

        @NotNull(message = "Tax category ID is required")
        @Positive(message = "Tax category ID must be positive")
        Long taxCategoryId,

        Map<String, Object> specs,

        List<@NotNull(message = "Category ID must not be null") @Positive(message = "Category ID must be positive") Long>
                categoryIds,

        Boolean publish) {

    public boolean shouldPublish() {
        return Boolean.TRUE.equals(publish);
    }
}
