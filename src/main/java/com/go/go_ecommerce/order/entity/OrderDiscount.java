package com.go.go_ecommerce.order.entity;

import com.go.go_ecommerce.pricing.entity.Promotion;
import com.go.go_ecommerce.shared.entity.CreatedAtEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Immutable;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Entity
@Table(name = "order_discounts")
public class OrderDiscount extends CreatedAtEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id", updatable = false)
    private Promotion promotion;

    @Column(name = "code", updatable = false, columnDefinition = "citext")
    private String code;

    @Column(name = "description", nullable = false, updatable = false)
    private String description;

    /** Discount amount in integer piasters (> 0). */
    @Column(name = "amount", nullable = false, updatable = false)
    private Long amount;

    OrderDiscount(Order order, Promotion promotion, String code, String description, Long amount) {
        this.order = order;
        this.promotion = promotion;
        this.code = code;
        this.description = description;
        this.amount = amount;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        OrderDiscount other = (OrderDiscount) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
