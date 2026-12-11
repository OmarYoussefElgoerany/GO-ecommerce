package com.go.go_ecommerce.fulfillment.entity;

import jakarta.persistence.EnumeratedValue;

public enum ReturnItemReason {
    WRONG_SIZE("wrong_size"),
    DEFECTIVE("defective"),
    NOT_AS_DESCRIBED("not_as_described"),
    CHANGED_MIND("changed_mind"),
    OTHER("other");

    @EnumeratedValue
    private final String value;

    ReturnItemReason(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
