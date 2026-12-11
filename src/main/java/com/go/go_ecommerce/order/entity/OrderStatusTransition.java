package com.go.go_ecommerce.order.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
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
@Table(name = "order_status_transitions")
public class OrderStatusTransition {

    @EmbeddedId
    private OrderStatusTransitionId id;

    public OrderStatusTransition(OrderStatusTransitionId id) {
        this.id = id;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        OrderStatusTransition other = (OrderStatusTransition) o;
        return Objects.equals(id, other.getId());
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(id);
    }
}
