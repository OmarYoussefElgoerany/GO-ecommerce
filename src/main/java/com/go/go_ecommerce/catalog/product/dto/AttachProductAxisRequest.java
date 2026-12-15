package com.go.go_ecommerce.catalog.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record AttachProductAxisRequest(
        @NotNull(message = "Attribute ID is required")
        @Positive(message = "Attribute ID must be positive")
        Long attributeId,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
