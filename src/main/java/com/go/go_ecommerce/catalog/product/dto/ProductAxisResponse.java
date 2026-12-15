package com.go.go_ecommerce.catalog.product.dto;

import com.go.go_ecommerce.catalog.entity.ProductAttribute;

public record ProductAxisResponse(Long attributeId, String code, String name, String nameAr, int position) {

    public static ProductAxisResponse from(ProductAttribute pa) {
        return new ProductAxisResponse(
                pa.getAttribute().getId(),
                pa.getAttribute().getCode(),
                pa.getAttribute().getName(),
                pa.getAttribute().getNameAr(),
                pa.getPosition());
    }
}
