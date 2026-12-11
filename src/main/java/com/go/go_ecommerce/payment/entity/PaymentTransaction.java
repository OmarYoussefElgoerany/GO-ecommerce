package com.go.go_ecommerce.payment.entity;

import com.go.go_ecommerce.order.entity.Order;
import com.go.go_ecommerce.shared.entity.CreatedAtEntity;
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
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Entity
@Table(
        name = "payment_transactions",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "payment_transactions_provider_provider_transaction_id_key",
                        columnNames = {"provider", "provider_transaction_id"}))
public class PaymentTransaction extends CreatedAtEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false, updatable = false)
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "refund_id", updatable = false)
    private Refund refund;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false)
    private PaymentTransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false)
    private PaymentTransactionStatus status;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency = "EGP";

    /** Transaction amount in integer piasters (> 0). */
    @Column(name = "amount", nullable = false, updatable = false)
    private Long amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, updatable = false)
    private PaymentProvider provider;

    @Column(name = "provider_transaction_id", updatable = false)
    private String providerTransactionId;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false)
    private String idempotencyKey;

    @Column(name = "failure_code", updatable = false)
    private String failureCode;

    @Column(name = "failure_message", updatable = false)
    private String failureMessage;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_response", nullable = false, updatable = false)
    private JsonNode rawResponse = JsonNodeFactory.instance.objectNode();

    @Builder
    public PaymentTransaction(
            Payment payment,
            Refund refund,
            PaymentTransactionType type,
            PaymentTransactionStatus status,
            String currency,
            Long amount,
            PaymentProvider provider,
            String providerTransactionId,
            String idempotencyKey,
            String failureCode,
            String failureMessage,
            JsonNode rawResponse) {
        this.payment = payment;
        this.order = payment != null ? payment.getOrder() : null;
        this.refund = refund;
        this.type = type;
        this.status = status;
        this.currency = currency != null ? currency : "EGP";
        this.amount = amount;
        this.provider = provider;
        this.providerTransactionId = providerTransactionId;
        this.idempotencyKey = idempotencyKey;
        this.failureCode = failureCode;
        this.failureMessage = failureMessage;
        this.rawResponse = rawResponse != null ? rawResponse : JsonNodeFactory.instance.objectNode();
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        PaymentTransaction other = (PaymentTransaction) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
