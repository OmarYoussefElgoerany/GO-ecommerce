package com.go.go_ecommerce.fulfillment.entity;

import com.go.go_ecommerce.order.entity.Order;
import com.go.go_ecommerce.order.entity.OrderItem;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "return_items")
public class ReturnItem {

    @EmbeddedId
    private ReturnItemId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("returnId")
    @JoinColumn(name = "return_id", nullable = false, updatable = false)
    private Return returnRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("orderItemId")
    @JoinColumn(name = "order_item_id", nullable = false, updatable = false)
    private OrderItem orderItem;

    @Column(name = "quantity", nullable = false, updatable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", updatable = false)
    private ReturnItemReason reason;

    @Column(name = "restock", nullable = false, updatable = false)
    private boolean restock = true;

    ReturnItem(Return returnRequest, OrderItem orderItem, Integer quantity, ReturnItemReason reason, boolean restock) {
        this.returnRequest = returnRequest;
        this.orderItem = orderItem;
        this.order = returnRequest != null ? returnRequest.getOrder() : null;
        this.quantity = quantity;
        this.reason = reason;
        this.restock = restock;
        this.id = new ReturnItemId(
                returnRequest != null ? returnRequest.getId() : null,
                orderItem != null ? orderItem.getId() : null);
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        ReturnItem other = (ReturnItem) o;
        return id != null
                && id.getReturnId() != null
                && id.getOrderItemId() != null
                && Objects.equals(id, other.getId());
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(id);
    }
}
