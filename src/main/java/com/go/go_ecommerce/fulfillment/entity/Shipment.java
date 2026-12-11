package com.go.go_ecommerce.fulfillment.entity;

import com.go.go_ecommerce.order.entity.Order;
import com.go.go_ecommerce.order.entity.OrderItem;
import com.go.go_ecommerce.shared.entity.AuditableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "shipments",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "shipments_order_id_id_key",
                    columnNames = {"order_id", "id"}),
            @UniqueConstraint(
                    name = "shipments_carrier_tracking_number_key",
                    columnNames = {"carrier", "tracking_number"})
        })
public class Shipment extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Generated(event = EventType.INSERT)
    @Column(name = "public_id", nullable = false, unique = true, insertable = false, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ShipmentStatus status = ShipmentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "carrier")
    private ShippingCarrier carrier;

    @Column(name = "tracking_number")
    private String trackingNumber;

    /** Cash-on-delivery amount to collect at door in integer piasters. */
    @Column(name = "cod_amount", nullable = false)
    private Long codAmount = 0L;

    @Column(name = "shipped_at")
    private Instant shippedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "shipment", cascade = CascadeType.PERSIST)
    private List<ShipmentItem> items = new ArrayList<>();

    @Builder
    public Shipment(
            Order order,
            ShipmentStatus status,
            ShippingCarrier carrier,
            String trackingNumber,
            Long codAmount,
            Instant shippedAt,
            Instant deliveredAt) {
        this.order = order;
        this.status = status != null ? status : ShipmentStatus.PENDING;
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.codAmount = codAmount != null ? codAmount : 0L;
        this.shippedAt = shippedAt;
        this.deliveredAt = deliveredAt;
    }

    public List<ShipmentItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public ShipmentItem addItem(OrderItem orderItem, Integer quantity) {
        ShipmentItem item = new ShipmentItem(this, orderItem, quantity);
        this.items.add(item);
        return item;
    }

    public void assignTracking(ShippingCarrier carrier, String trackingNumber) {
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
    }

    public void markShipped(ShippingCarrier carrier, String trackingNumber, Instant shippedAt) {
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.shippedAt = shippedAt;
        this.status = ShipmentStatus.SHIPPED;
    }

    public void markDelivered(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
        this.status = ShipmentStatus.DELIVERED;
    }

    public void transitionStatus(ShipmentStatus status) {
        this.status = status;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Shipment other = (Shipment) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
