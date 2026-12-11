package com.go.go_ecommerce.order.entity;

import jakarta.persistence.EnumeratedValue;

public enum OrderPaymentStatus {
    UNPAID("unpaid"),
    AUTHORIZED("authorized"),
    PAID("paid"),
    PARTIALLY_REFUNDED("partially_refunded"),
    REFUNDED("refunded"),
    VOIDED("voided");

    @EnumeratedValue
    private final String value;

    OrderPaymentStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
