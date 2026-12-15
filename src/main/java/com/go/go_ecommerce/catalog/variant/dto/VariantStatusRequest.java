package com.go.go_ecommerce.catalog.variant.dto;

import jakarta.validation.constraints.NotNull;

public record VariantStatusRequest(@NotNull(message = "Active flag is required") Boolean active) {}
