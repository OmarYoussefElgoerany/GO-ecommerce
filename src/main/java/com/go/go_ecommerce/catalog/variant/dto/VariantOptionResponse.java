package com.go.go_ecommerce.catalog.variant.dto;

public record VariantOptionResponse(
        Long attributeId,
        String attributeCode,
        String attributeName,
        Long attributeValueId,
        String valueCode,
        String label,
        String labelAr) {}
