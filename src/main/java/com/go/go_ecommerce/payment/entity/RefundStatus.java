package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum RefundStatus {
    PENDING("pending"),
    PROCESSING("processing"),
    SUCCEEDED("succeeded"),
    FAILED("failed");

    @EnumeratedValue
    private final String value;

    RefundStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
