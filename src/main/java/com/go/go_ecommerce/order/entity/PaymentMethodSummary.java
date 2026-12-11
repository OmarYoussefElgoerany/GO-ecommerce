package com.go.go_ecommerce.order.entity;

import jakarta.persistence.EnumeratedValue;

public enum PaymentMethodSummary {
    CARD("card"),
    WALLET("wallet"),
    FAWRY("fawry"),
    COD("cod"),
    STORE_CREDIT("store_credit"),
    SPLIT("split");

    @EnumeratedValue
    private final String value;

    PaymentMethodSummary(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
