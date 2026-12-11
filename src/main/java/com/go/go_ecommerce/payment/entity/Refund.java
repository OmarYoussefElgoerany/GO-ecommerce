package com.go.go_ecommerce.payment.entity;

import com.go.go_ecommerce.fulfillment.entity.Return;
import com.go.go_ecommerce.order.entity.Order;
import com.go.go_ecommerce.shared.entity.AuditableEntity;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
        name = "refunds",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "refunds_order_id_id_key",
                        columnNames = {"order_id", "id"}))
public class Refund extends AuditableEntity {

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "return_id", updatable = false)
    private Return returnRequest;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RefundStatus status = RefundStatus.PENDING;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency = "EGP";

    /** Order-level refund amount in integer piasters (> 0). */
    @Column(name = "amount", nullable = false, updatable = false)
    private Long amount;

    @Column(name = "reason", nullable = false, updatable = false)
    private String reason;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private String idempotencyKey;

    @Builder
    public Refund(
            Order order,
            Return returnRequest,
            RefundStatus status,
            String currency,
            Long amount,
            String reason,
            String idempotencyKey) {
        this.order = order;
        this.returnRequest = returnRequest;
        this.status = status != null ? status : RefundStatus.PENDING;
        this.currency = currency != null ? currency : "EGP";
        this.amount = amount;
        this.reason = reason;
        this.idempotencyKey = idempotencyKey;
    }

    public void transitionStatus(RefundStatus status) {
        this.status = status;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Refund other = (Refund) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
