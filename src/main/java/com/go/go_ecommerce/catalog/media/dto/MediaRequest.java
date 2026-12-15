package com.go.go_ecommerce.catalog.media.dto;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record MediaRequest(
        @NotBlank(message = "URL is required")
        @Size(max = 2048, message = "URL must not exceed 2048 characters")
        @Pattern(regexp = CatalogConstraints.URL_REGEX, message = "URL must start with http:// or https://")
        String url,

        @Size(max = 500, message = "Alt text must not exceed 500 characters")
        String altText,

        @PositiveOrZero(message = "Position must be zero or positive")
        Integer position,

        @Positive(message = "Variant ID must be positive")
        Long variantId) {}
