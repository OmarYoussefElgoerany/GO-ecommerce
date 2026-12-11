package com.go.go_ecommerce.catalog.entity;

import jakarta.persistence.EnumeratedValue;

public enum ProductStatus {
    DRAFT("draft"),
    ACTIVE("active"),
    ARCHIVED("archived");

    @EnumeratedValue
    private final String value;

    ProductStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
