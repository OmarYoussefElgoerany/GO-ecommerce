package com.go.go_ecommerce.catalog.attribute.dto;

import com.go.go_ecommerce.catalog.entity.AttributeValue;

public record AttributeValueResponse(
        Long id, Long attributeId, String code, String label, String labelAr, int position) {

    public static AttributeValueResponse from(AttributeValue value) {
        return new AttributeValueResponse(
                value.getId(),
                value.getAttribute().getId(),
                value.getCode(),
                value.getLabel(),
                value.getLabelAr(),
                value.getPosition());
    }
}
