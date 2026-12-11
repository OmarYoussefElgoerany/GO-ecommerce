package com.go.go_ecommerce.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
public class OrderStatusTransitionId implements Serializable {

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, updatable = false)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, updatable = false)
    private OrderStatus toStatus;

    public OrderStatusTransitionId(OrderStatus fromStatus, OrderStatus toStatus) {
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderStatusTransitionId other)) return false;
        return fromStatus == other.fromStatus && toStatus == other.toStatus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(fromStatus, toStatus);
    }
}
