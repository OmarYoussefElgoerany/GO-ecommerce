package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum PaymentStatus {
    PENDING("pending"),
    AUTHORIZED("authorized"),
    CAPTURED("captured"),
    PARTIALLY_REFUNDED("partially_refunded"),
    REFUNDED("refunded"),
    VOIDED("voided"),
    FAILED("failed");

    @EnumeratedValue
    private final String value;

    PaymentStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
