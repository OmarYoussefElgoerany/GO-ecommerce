package com.go.go_ecommerce.catalog.attribute.dto;

public record AttributeValueResponse(
        Long id, Long attributeId, String code, String label, String labelAr, int position) {}
