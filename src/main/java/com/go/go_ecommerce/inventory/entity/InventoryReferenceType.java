package com.go.go_ecommerce.inventory.entity;

import jakarta.persistence.EnumeratedValue;

public enum InventoryReferenceType {
    ORDER("order"),
    CART("cart"),
    RESERVATION("reservation"),
    RETURN("return"),
    SHIPMENT("shipment"),
    MANUAL("manual");

    @EnumeratedValue
    private final String value;

    InventoryReferenceType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
