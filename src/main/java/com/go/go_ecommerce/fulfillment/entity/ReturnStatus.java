package com.go.go_ecommerce.fulfillment.entity;

import jakarta.persistence.EnumeratedValue;

public enum ReturnStatus {
    REQUESTED("requested"),
    APPROVED("approved"),
    RECEIVED("received"),
    REFUNDED("refunded"),
    REJECTED("rejected");

    @EnumeratedValue
    private final String value;

    ReturnStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
