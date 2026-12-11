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
public class ReturnItemId implements Serializable {

    @Column(name = "return_id", nullable = false, updatable = false)
    private Long returnId;

    @Column(name = "order_item_id", nullable = false, updatable = false)
    private Long orderItemId;

    public ReturnItemId(Long returnId, Long orderItemId) {
        this.returnId = returnId;
        this.orderItemId = orderItemId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReturnItemId other)) return false;
        return Objects.equals(returnId, other.returnId) && Objects.equals(orderItemId, other.orderItemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(returnId, orderItemId);
    }
}
