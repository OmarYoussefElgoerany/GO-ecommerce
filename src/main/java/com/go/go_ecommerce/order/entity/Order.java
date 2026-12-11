package com.go.go_ecommerce.order.entity;

import com.go.go_ecommerce.cart.entity.Cart;
import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.pricing.entity.Promotion;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DynamicUpdate
@Entity
@Table(name = "orders")
public class Order extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Generated(event = EventType.INSERT)
    @Column(name = "public_id", nullable = false, unique = true, insertable = false, updatable = false)
    private UUID publicId;

    @Generated(event = EventType.INSERT)
    @Column(name = "order_number", nullable = false, unique = true, insertable = false, updatable = false)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", updatable = false)
    private Cart cart;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private OrderPaymentStatus paymentStatus = OrderPaymentStatus.UNPAID;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method_summary")
    private PaymentMethodSummary paymentMethodSummary;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency = "EGP";

    /** Cached VAT-inclusive subtotal in integer piasters. Frozen after placement. */
    @Column(name = "subtotal", nullable = false, updatable = false)
    private Long subtotal;

    /** Cached discount total in integer piasters. Frozen after placement. */
    @Column(name = "discount_total", nullable = false, updatable = false)
    private Long discountTotal = 0L;

    /** Cached shipping total in integer piasters. Frozen after placement. */
    @Column(name = "shipping_total", nullable = false, updatable = false)
    private Long shippingTotal = 0L;

    /** Cached extracted VAT total in integer piasters (contained inside grandTotal). Frozen after placement. */
    @Column(name = "tax_total", nullable = false, updatable = false)
    private Long taxTotal = 0L;

    /** Cached grand total in integer piasters (= subtotal - discountTotal + shippingTotal). Frozen after placement. */
    @Column(name = "grand_total", nullable = false, updatable = false)
    private Long grandTotal;

    @Column(name = "customer_email", nullable = false, updatable = false, columnDefinition = "citext")
    private String customerEmail;

    @Column(name = "customer_phone", nullable = false, updatable = false, columnDefinition = "eg_mobile")
    private String customerPhone;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "shipping_address", nullable = false, updatable = false)
    private OrderAddressSnapshot shippingAddress;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "billing_address", updatable = false)
    private OrderAddressSnapshot billingAddress;

    @Column(name = "notes")
    private String notes;

    @Column(name = "checkout_idempotency_key", nullable = false, unique = true, updatable = false)
    private String checkoutIdempotencyKey;

    @Generated(event = EventType.INSERT)
    @Column(name = "placed_at", nullable = false, insertable = false, updatable = false)
    private Instant placedAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancel_reason")
    private String cancelReason;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    private List<OrderItem> items = new ArrayList<>();

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    private List<OrderDiscount> discounts = new ArrayList<>();

    @Builder
    public Order(
            User user,
            Cart cart,
            OrderStatus status,
            OrderPaymentStatus paymentStatus,
            PaymentMethodSummary paymentMethodSummary,
            String currency,
            Long subtotal,
            Long discountTotal,
            Long shippingTotal,
            Long taxTotal,
            Long grandTotal,
            String customerEmail,
            String customerPhone,
            OrderAddressSnapshot shippingAddress,
            OrderAddressSnapshot billingAddress,
            String notes,
            String checkoutIdempotencyKey,
            Instant confirmedAt) {
        this.user = user;
        this.cart = cart;
        this.status = status != null ? status : OrderStatus.PENDING_PAYMENT;
        this.paymentStatus = paymentStatus != null ? paymentStatus : OrderPaymentStatus.UNPAID;
        this.paymentMethodSummary = paymentMethodSummary;
        this.currency = currency != null ? currency : "EGP";
        this.subtotal = subtotal;
        this.discountTotal = discountTotal != null ? discountTotal : 0L;
        this.shippingTotal = shippingTotal != null ? shippingTotal : 0L;
        this.taxTotal = taxTotal != null ? taxTotal : 0L;
        this.grandTotal = grandTotal;
        this.customerEmail = customerEmail;
        this.customerPhone = customerPhone;
        this.shippingAddress = shippingAddress;
        this.billingAddress = billingAddress;
        this.notes = notes;
        this.checkoutIdempotencyKey = checkoutIdempotencyKey;
        this.confirmedAt = confirmedAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<OrderDiscount> getDiscounts() {
        return Collections.unmodifiableList(discounts);
    }

    public OrderItem addItem(OrderItem item) {
        item.assignOrder(this);
        this.items.add(item);
        return item;
    }

    public OrderItem addItem(
            ProductVariant variant,
            String sku,
            String productTitle,
            String variantTitle,
            Map<String, String> attributesSnapshot,
            String imageUrl,
            Long unitListPrice,
            Long unitPrice,
            Integer quantity,
            Long discountTotal,
            String taxCategoryCode,
            BigDecimal taxRate,
            Long taxAmount,
            Long lineTotal) {
        OrderItem item = new OrderItem(
                this,
                variant,
                sku,
                productTitle,
                variantTitle,
                attributesSnapshot,
                imageUrl,
                unitListPrice,
                unitPrice,
                quantity,
                discountTotal,
                taxCategoryCode,
                taxRate,
                taxAmount,
                lineTotal);
        this.items.add(item);
        return item;
    }

    public OrderDiscount addDiscount(Promotion promotion, String code, String description, Long amount) {
        OrderDiscount discount = new OrderDiscount(this, promotion, code, description, amount);
        this.discounts.add(discount);
        return discount;
    }

    public void confirm(Instant confirmedAt) {
        this.status = OrderStatus.CONFIRMED;
        if (this.confirmedAt == null) {
            this.confirmedAt = confirmedAt;
        }
    }

    public void transitionStatus(OrderStatus targetStatus) {
        this.status = targetStatus;
    }

    public void cancel(String cancelReason, Instant cancelledAt) {
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
        this.cancelReason = cancelReason;
    }

    public void close(Instant closedAt) {
        this.status = OrderStatus.CLOSED;
        if (this.closedAt == null) {
            this.closedAt = closedAt;
        }
    }

    public void updatePaymentTracking(OrderPaymentStatus paymentStatus, PaymentMethodSummary paymentMethodSummary) {
        this.paymentStatus = paymentStatus;
        this.paymentMethodSummary = paymentMethodSummary;
    }

    public void updateNotes(String notes) {
        this.notes = notes;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Order other = (Order) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
