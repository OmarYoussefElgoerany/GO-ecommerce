package com.go.go_ecommerce.payment.entity;

import jakarta.persistence.EnumeratedValue;

public enum PaymentTransactionType {
    AUTHORIZE("authorize"),
    CAPTURE("capture"),
    VOID("void"),
    REFUND("refund"),
    CHARGEBACK("chargeback"),
    COD_COLLECT("cod_collect");

    @EnumeratedValue
    private final String value;

    PaymentTransactionType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
