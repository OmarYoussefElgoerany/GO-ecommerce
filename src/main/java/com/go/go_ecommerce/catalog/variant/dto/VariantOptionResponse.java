package com.go.go_ecommerce.catalog.variant.dto;

import com.go.go_ecommerce.catalog.entity.VariantAttributeValue;

public record VariantOptionResponse(
        Long attributeId,
        String attributeCode,
        String attributeName,
        Long attributeValueId,
        String valueCode,
        String label,
        String labelAr) {

    public static VariantOptionResponse from(VariantAttributeValue vav) {
        return new VariantOptionResponse(
                vav.getAttribute().getId(),
                vav.getAttribute().getCode(),
                vav.getAttribute().getName(),
                vav.getAttributeValue().getId(),
                vav.getAttributeValue().getCode(),
                vav.getAttributeValue().getLabel(),
                vav.getAttributeValue().getLabelAr());
    }
}
