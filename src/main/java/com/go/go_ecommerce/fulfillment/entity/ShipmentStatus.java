package com.go.go_ecommerce.fulfillment.entity;

import jakarta.persistence.EnumeratedValue;

public enum ShipmentStatus {
    PENDING("pending"),
    PACKED("packed"),
    SHIPPED("shipped"),
    IN_TRANSIT("in_transit"),
    DELIVERED("delivered"),
    RETURNED_TO_SENDER("returned_to_sender"),
    CANCELLED("cancelled");

    @EnumeratedValue
    private final String value;

    ShipmentStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
