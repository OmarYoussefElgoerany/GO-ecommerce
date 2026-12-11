package com.go.go_ecommerce.inventory.entity;

import com.go.go_ecommerce.catalog.entity.ProductVariant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * Single-location stock level per variant.
 *
 * <p>Note: Checkout reservations and captures must use conditional atomic SQL updates that also
 * increment {@code version = version + 1} so concurrent JPA {@code @Version} admin adjustments
 * detect stock changes.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "inventory_levels")
public class InventoryLevel {

    @Id
    @Column(name = "variant_id", nullable = false, updatable = false)
    private Long variantId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "variant_id", nullable = false, updatable = false)
    private ProductVariant variant;

    @Column(name = "on_hand", nullable = false)
    private Integer onHand = 0;

    @Column(name = "reserved", nullable = false)
    private Integer reserved = 0;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "available", insertable = false, updatable = false)
    private Integer available;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    public InventoryLevel(ProductVariant variant, Integer onHand) {
        this.variant = variant;
        this.variantId = variant != null ? variant.getId() : null;
        this.onHand = onHand != null ? onHand : 0;
        this.reserved = 0;
    }

    public void adjustOnHand(Integer newOnHand) {
        this.onHand = newOnHand;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        InventoryLevel other = (InventoryLevel) o;
        return variantId != null && variantId.equals(other.getVariantId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
