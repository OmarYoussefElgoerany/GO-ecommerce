package com.go.go_ecommerce.integration.entity;

import jakarta.persistence.EnumeratedValue;

public enum IdempotencyStatus {
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    FAILED("failed");

    @EnumeratedValue
    private final String value;

    IdempotencyStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
