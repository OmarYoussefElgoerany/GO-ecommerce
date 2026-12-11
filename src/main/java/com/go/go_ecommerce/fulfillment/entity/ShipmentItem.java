package com.go.go_ecommerce.fulfillment.entity;

import com.go.go_ecommerce.order.entity.Order;
import com.go.go_ecommerce.order.entity.OrderItem;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Immutable;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Entity
@Table(name = "shipment_items")
public class ShipmentItem {

    @EmbeddedId
    private ShipmentItemId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("shipmentId")
    @JoinColumn(name = "shipment_id", nullable = false, updatable = false)
    private Shipment shipment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("orderItemId")
    @JoinColumn(name = "order_item_id", nullable = false, updatable = false)
    private OrderItem orderItem;

    @Column(name = "quantity", nullable = false, updatable = false)
    private Integer quantity;

    ShipmentItem(Shipment shipment, OrderItem orderItem, Integer quantity) {
        this.shipment = shipment;
        this.orderItem = orderItem;
        this.order = shipment != null ? shipment.getOrder() : null;
        this.quantity = quantity;
        this.id = new ShipmentItemId(
                shipment != null ? shipment.getId() : null,
                orderItem != null ? orderItem.getId() : null);
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        ShipmentItem other = (ShipmentItem) o;
        return id != null
                && id.getShipmentId() != null
                && id.getOrderItemId() != null
                && Objects.equals(id, other.getId());
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(id);
    }
}
