package com.go.go_ecommerce.catalog.attribute.dto;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateAttributeValueRequest(
        @NotBlank(message = "Code is required")
        @Size(max = 60, message = "Code must not exceed 60 characters")
        @Pattern(regexp = CatalogConstraints.SLUG_REGEX, message = "Code " + CatalogConstraints.SLUG_MESSAGE)
        String code,

        @NotBlank(message = "Label is required")
        @Size(max = 120, message = "Label must not exceed 120 characters")
        String label,

        @Size(max = 120, message = "Arabic label must not exceed 120 characters")
        String labelAr,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
