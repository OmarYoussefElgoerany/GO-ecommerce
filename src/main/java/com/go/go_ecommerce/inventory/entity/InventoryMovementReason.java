package com.go.go_ecommerce.inventory.entity;

import jakarta.persistence.EnumeratedValue;

public enum InventoryMovementReason {
    INITIAL_STOCK("initial_stock"),
    RESTOCK("restock"),
    ADJUSTMENT("adjustment"),
    DAMAGE("damage"),
    RESERVATION("reservation"),
    RESERVATION_RELEASE("reservation_release"),
    RESERVATION_EXPIRED("reservation_expired"),
    SALE("sale"),
    CANCELLATION("cancellation"),
    RETURN_RESTOCK("return_restock"),
    COD_REFUSED("cod_refused");

    @EnumeratedValue
    private final String value;

    InventoryMovementReason(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
