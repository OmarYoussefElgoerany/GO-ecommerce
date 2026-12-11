package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum WebhookProvider {
    PAYMOB("paymob"),
    FAWRY("fawry");

    @EnumeratedValue
    private final String value;

    WebhookProvider(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
