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
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "returns",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "returns_order_id_id_key",
                        columnNames = {"order_id", "id"}))
public class Return extends AuditableEntity {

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
    private ReturnStatus status = ReturnStatus.REQUESTED;

    @Column(name = "reason")
    private String reason;

    @Generated(event = EventType.INSERT)
    @Column(name = "requested_at", nullable = false, insertable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "returnRequest", cascade = CascadeType.PERSIST)
    private List<ReturnItem> items = new ArrayList<>();

    public Return(Order order, String reason) {
        this.order = order;
        this.reason = reason;
        this.status = ReturnStatus.REQUESTED;
    }

    public List<ReturnItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public ReturnItem addItem(OrderItem orderItem, Integer quantity, ReturnItemReason reason, boolean restock) {
        ReturnItem item = new ReturnItem(this, orderItem, quantity, reason, restock);
        this.items.add(item);
        return item;
    }

    public void approve() {
        this.status = ReturnStatus.APPROVED;
    }

    public void markReceived(Instant receivedAt) {
        this.receivedAt = receivedAt;
        this.status = ReturnStatus.RECEIVED;
    }

    public void markRefunded(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
        this.status = ReturnStatus.REFUNDED;
    }

    public void reject(String reason, Instant resolvedAt) {
        this.reason = reason;
        this.resolvedAt = resolvedAt;
        this.status = ReturnStatus.REJECTED;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Return other = (Return) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
