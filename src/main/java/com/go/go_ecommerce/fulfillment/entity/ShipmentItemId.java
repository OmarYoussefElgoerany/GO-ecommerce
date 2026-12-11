package com.go.go_ecommerce.fulfillment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
public class ShipmentItemId implements Serializable {

    @Column(name = "shipment_id", nullable = false, updatable = false)
    private Long shipmentId;

    @Column(name = "order_item_id", nullable = false, updatable = false)
    private Long orderItemId;

    public ShipmentItemId(Long shipmentId, Long orderItemId) {
        this.shipmentId = shipmentId;
        this.orderItemId = orderItemId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShipmentItemId other)) return false;
        return Objects.equals(shipmentId, other.shipmentId) && Objects.equals(orderItemId, other.orderItemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(shipmentId, orderItemId);
    }
}
