package com.go.go_ecommerce.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Immutable;

/**
 * Read-only JPA projection of the monthly RANGE-partitioned {@code inventory_movements} ledger.
 *
 * <p>All inserts into {@code inventory_movements} must be executed via {@code JdbcClient} / native
 * SQL so PostgreSQL natively generates {@code id} ({@code GENERATED ALWAYS AS IDENTITY}),
 * {@code created_at} ({@code DEFAULT now()}), and routes rows to the target partition.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Entity
@IdClass(InventoryMovementId.class)
@Table(name = "inventory_movements")
public class InventoryMovement {

    @Id
    @Column(name = "id", nullable = false, insertable = false, updatable = false)
    private Long id;

    @Column(name = "variant_id", nullable = false, insertable = false, updatable = false)
    private Long variantId;

    @Column(name = "delta_on_hand", nullable = false, insertable = false, updatable = false)
    private Integer deltaOnHand;

    @Column(name = "delta_reserved", nullable = false, insertable = false, updatable = false)
    private Integer deltaReserved;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, insertable = false, updatable = false)
    private InventoryMovementReason reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", insertable = false, updatable = false)
    private InventoryReferenceType referenceType;

    @Column(name = "reference_id", insertable = false, updatable = false)
    private Long referenceId;

    @Column(name = "note", insertable = false, updatable = false)
    private String note;

    @Column(name = "created_by", nullable = false, insertable = false, updatable = false)
    private String createdBy;

    @Id
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        InventoryMovement other = (InventoryMovement) o;
        return id != null
                && createdAt != null
                && Objects.equals(id, other.getId())
                && Objects.equals(createdAt, other.getCreatedAt());
    }

    @Override
    public final int hashCode() {
        return Objects.hash(id, createdAt);
    }
}
