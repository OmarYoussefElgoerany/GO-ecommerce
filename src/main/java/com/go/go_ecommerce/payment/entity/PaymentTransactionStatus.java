package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum PaymentTransactionStatus {
    SUCCEEDED("succeeded"),
    FAILED("failed");

    @EnumeratedValue
    private final String value;

    PaymentTransactionStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
