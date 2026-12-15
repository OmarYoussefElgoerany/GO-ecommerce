package com.go.go_ecommerce.catalog.attribute.dto;

import com.go.go_ecommerce.catalog.entity.Attribute;

public record AttributeResponse(Long id, String code, String name, String nameAr, int position) {

    public static AttributeResponse from(Attribute attribute) {
        return new AttributeResponse(
                attribute.getId(),
                attribute.getCode(),
                attribute.getName(),
                attribute.getNameAr(),
                attribute.getPosition());
    }
}
