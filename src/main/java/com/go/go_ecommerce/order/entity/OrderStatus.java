package com.go.go_ecommerce.order.entity;

import jakarta.persistence.EnumeratedValue;

public enum OrderStatus {
    PENDING_PAYMENT("pending_payment"),
    CONFIRMED("confirmed"),
    PARTIALLY_SHIPPED("partially_shipped"),
    SHIPPED("shipped"),
    DELIVERED("delivered"),
    RETURNED_TO_SENDER("returned_to_sender"),
    CANCELLED("cancelled"),
    CLOSED("closed");

    @EnumeratedValue
    private final String value;

    OrderStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
