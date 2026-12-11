package com.go.go_ecommerce.inventory.entity;

import jakarta.persistence.EnumeratedValue;

public enum ReservationStatus {
    ACTIVE("active"),
    COMMITTED("committed"),
    RELEASED("released"),
    EXPIRED("expired");

    @EnumeratedValue
    private final String value;

    ReservationStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
