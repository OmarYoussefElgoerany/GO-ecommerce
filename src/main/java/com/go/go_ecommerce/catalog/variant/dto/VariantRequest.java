package com.go.go_ecommerce.catalog.variant.dto;

import com.go.go_ecommerce.catalog.CatalogConstraints;
import com.go.go_ecommerce.shared.model.Money;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@ValidCompareAtPrice
public record VariantRequest(
        @NotBlank(message = "SKU is required")
        @Size(max = 80, message = "SKU must not exceed 80 characters")
        @Pattern(regexp = CatalogConstraints.SKU_REGEX, message = "SKU " + CatalogConstraints.SKU_MESSAGE)
        String sku,

        @Size(max = 80, message = "Barcode must not exceed 80 characters")
        String barcode,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @NotNull(message = "Price amount is required")
        @PositiveOrZero(message = "Price amount must be zero or positive")
        Long priceAmount,

        @PositiveOrZero(message = "Compare-at amount must be zero or positive")
        Long compareAtAmount,

        @Pattern(regexp = CatalogConstraints.CURRENCY_REGEX, message = "Currency must be a 3-letter ISO code")
        String currency,

        @PositiveOrZero(message = "Weight in grams must be zero or positive")
        Integer weightGrams,

        Boolean active) {

    public String resolvedCurrency() {
        return currency == null || currency.isBlank() ? Money.DEFAULT_CURRENCY : currency.trim();
    }

    public boolean isActive() {
        return active == null || active;
    }
}
