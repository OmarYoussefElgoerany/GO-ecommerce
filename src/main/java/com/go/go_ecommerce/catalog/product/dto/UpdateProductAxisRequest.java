package com.go.go_ecommerce.catalog.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateProductAxisRequest(
        @NotNull(message = "Position is required")
        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
