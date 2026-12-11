package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum PaymentProvider {
    PAYMOB("paymob"),
    FAWRY("fawry"),
    COD("cod"),
    MANUAL("manual");

    @EnumeratedValue
    private final String value;

    PaymentProvider(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
