package com.go.go_ecommerce.identity.entity;

import jakarta.persistence.EnumeratedValue;

public enum UserStatus {
    PENDING_VERIFICATION("pending_verification"),
    ACTIVE("active"),
    SUSPENDED("suspended"),
    DELETED("deleted");

    @EnumeratedValue
    private final String value;

    UserStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
