package com.go.go_ecommerce.catalog.attribute.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Attribute updates; {@code code} is immutable because it is embedded in variant option signatures.
 */
public record UpdateAttributeRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must not exceed 120 characters")
        String name,

        @Size(max = 120, message = "Arabic name must not exceed 120 characters")
        String nameAr,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
