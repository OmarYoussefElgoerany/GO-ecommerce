package com.go.go_ecommerce.cart.entity;

import jakarta.persistence.EnumeratedValue;

public enum CartStatus {
    ACTIVE("active"),
    MERGED("merged"),
    CONVERTED("converted"),
    ABANDONED("abandoned");

    @EnumeratedValue
    private final String value;

    CartStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
