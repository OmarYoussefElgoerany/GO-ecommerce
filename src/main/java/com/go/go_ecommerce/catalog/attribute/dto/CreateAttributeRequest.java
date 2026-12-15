package com.go.go_ecommerce.catalog.attribute.dto;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateAttributeRequest(
        @NotBlank(message = "Code is required")
        @Size(max = 60, message = "Code must not exceed 60 characters")
        @Pattern(
                regexp = CatalogConstraints.ATTRIBUTE_CODE_REGEX,
                message = "Code " + CatalogConstraints.ATTRIBUTE_CODE_MESSAGE)
        String code,

        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must not exceed 120 characters")
        String name,

        @Size(max = 120, message = "Arabic name must not exceed 120 characters")
        String nameAr,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position) {}
