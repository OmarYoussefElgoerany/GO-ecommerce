package com.go.go_ecommerce.identity.entity;

import jakarta.persistence.EnumeratedValue;

public enum UserRole {
    CUSTOMER("customer"),
    ADMIN("admin");

    @EnumeratedValue
    private final String value;

    UserRole(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
