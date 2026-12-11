package com.go.go_ecommerce.payment.entity;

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
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "payments_order_id_id_key",
                    columnNames = {"order_id", "id"}),
            @UniqueConstraint(
                    name = "payments_provider_provider_payment_id_key",
                    columnNames = {"provider", "provider_payment_id"})
        })
public class Payment extends AuditableEntity {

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
    @Column(name = "method", nullable = false, updatable = false)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, updatable = false)
    private PaymentProvider provider;

    @Column(name = "provider_payment_id")
    private String providerPaymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency = "EGP";

    /** Requested payment amount in integer piasters (> 0). */
    @Column(name = "amount_requested", nullable = false, updatable = false)
    private Long amountRequested;

    /** Authorized amount in integer piasters (<= amountRequested). */
    @Column(name = "amount_authorized", nullable = false)
    private Long amountAuthorized = 0L;

    /** Captured amount in integer piasters (<= amountAuthorized). */
    @Column(name = "amount_captured", nullable = false)
    private Long amountCaptured = 0L;

    /** Refunded amount in integer piasters (<= amountCaptured). */
    @Column(name = "amount_refunded", nullable = false)
    private Long amountRefunded = 0L;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private String idempotencyKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", nullable = false)
    private Map<String, Object> metadata = Map.of();

    @Builder
    public Payment(
            Order order,
            PaymentMethod method,
            PaymentProvider provider,
            String providerPaymentId,
            PaymentStatus status,
            String currency,
            Long amountRequested,
            Long amountAuthorized,
            Long amountCaptured,
            Long amountRefunded,
            String idempotencyKey,
            Map<String, Object> metadata) {
        this.order = order;
        this.method = method;
        this.provider = provider;
        this.providerPaymentId = providerPaymentId;
        this.status = status != null ? status : PaymentStatus.PENDING;
        this.currency = currency != null ? currency : "EGP";
        this.amountRequested = amountRequested;
        this.amountAuthorized = amountAuthorized != null ? amountAuthorized : 0L;
        this.amountCaptured = amountCaptured != null ? amountCaptured : 0L;
        this.amountRefunded = amountRefunded != null ? amountRefunded : 0L;
        this.idempotencyKey = idempotencyKey;
        this.metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
    }

    public void attachProviderPaymentId(String providerPaymentId) {
        this.providerPaymentId = providerPaymentId;
    }

    public void recordAuthorization(Long authorizedPiasters) {
        this.amountAuthorized = authorizedPiasters;
        this.status = PaymentStatus.AUTHORIZED;
    }

    public void recordCapture(Long capturedPiasters) {
        if (capturedPiasters != null && (this.amountAuthorized == null || this.amountAuthorized < capturedPiasters)) {
            this.amountAuthorized = capturedPiasters;
        }
        this.amountCaptured = capturedPiasters;
        this.status = PaymentStatus.CAPTURED;
    }

    public void recordRefund(Long totalRefundedPiasters, PaymentStatus nextStatus) {
        this.amountRefunded = totalRefundedPiasters;
        this.status = nextStatus;
    }

    public void markVoided() {
        this.status = PaymentStatus.VOIDED;
    }

    public void markFailed() {
        this.status = PaymentStatus.FAILED;
    }

    public void updateMetadata(Map<String, Object> metadata) {
        this.metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Payment other = (Payment) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
