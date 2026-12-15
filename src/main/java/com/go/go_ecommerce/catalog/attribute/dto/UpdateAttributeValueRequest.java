package com.go.go_ecommerce.catalog.attribute.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Attribute value updates; {@code code} is immutable because it is embedded in variant option signatures.
 */
public record UpdateAttributeValueRequest(
        @NotBlank(message = "Label is required")
        @Size(max = 120, message = "Label must not exceed 120 characters")
        String label,

        @Size(max = 120, message = "Arabic label must not exceed 120 characters")
        String labelAr,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
