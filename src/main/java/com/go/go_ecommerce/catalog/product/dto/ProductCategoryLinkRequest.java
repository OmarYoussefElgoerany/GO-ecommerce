package com.go.go_ecommerce.catalog.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ProductCategoryLinkRequest(
        @NotNull(message = "Category ID is required")
        @Positive(message = "Category ID must be positive")
        Long categoryId,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
