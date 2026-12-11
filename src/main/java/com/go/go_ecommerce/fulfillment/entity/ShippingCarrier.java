package com.go.go_ecommerce.fulfillment.entity;

import jakarta.persistence.EnumeratedValue;

public enum ShippingCarrier {
    BOSTA("bosta"),
    ARAMEX("aramex"),
    MYLERZ("mylerz"),
    R2S("r2s"),
    EGYPT_POST("egypt_post"),
    IN_HOUSE("in_house");

    @EnumeratedValue
    private final String value;

    ShippingCarrier(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
