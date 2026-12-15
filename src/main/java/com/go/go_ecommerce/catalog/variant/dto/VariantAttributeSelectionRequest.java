package com.go.go_ecommerce.catalog.variant.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VariantAttributeSelectionRequest(
        @NotNull(message = "Attribute ID is required")
        @Positive(message = "Attribute ID must be positive")
        Long attributeId,

        @NotNull(message = "Attribute value ID is required")
        @Positive(message = "Attribute value ID must be positive")
        Long attributeValueId) {}
