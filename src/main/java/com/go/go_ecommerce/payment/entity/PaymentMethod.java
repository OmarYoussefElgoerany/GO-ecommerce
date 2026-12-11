package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum PaymentMethod {
    CARD("card"),
    WALLET("wallet"),
    FAWRY("fawry"),
    COD("cod"),
    STORE_CREDIT("store_credit");

    @EnumeratedValue
    private final String value;

    PaymentMethod(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
