package com.go.go_ecommerce.order.entity;

import com.go.go_ecommerce.catalog.entity.ProductVariant;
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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@DynamicUpdate
@Entity
@Table(
        name = "order_items",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "order_items_order_id_variant_id_key",
                    columnNames = {"order_id", "variant_id"}),
            @UniqueConstraint(
                    name = "order_items_order_id_id_key",
                    columnNames = {"order_id", "id"})
        })
public class OrderItem extends CreatedAtEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false, updatable = false)
    private ProductVariant variant;

    @Column(name = "sku", nullable = false, updatable = false)
    private String sku;

    @Column(name = "product_title", nullable = false, updatable = false)
    private String productTitle;

    @Column(name = "variant_title", nullable = false, updatable = false)
    private String variantTitle;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes_snapshot", nullable = false, updatable = false)
    private Map<String, String> attributesSnapshot = Map.of();

    @Column(name = "image_url", updatable = false)
    private String imageUrl;

    /** Original / compare-at unit price in integer piasters. Frozen snapshot. */
    @Column(name = "unit_list_price", nullable = false, updatable = false)
    private Long unitListPrice;

    /** Selling unit price in integer piasters (VAT-inclusive). Frozen snapshot. */
    @Column(name = "unit_price", nullable = false, updatable = false)
    private Long unitPrice;

    @Column(name = "quantity", nullable = false, updatable = false)
    private Integer quantity;

    /** Allocated discount total for this line in integer piasters. Frozen snapshot. */
    @Column(name = "discount_total", nullable = false, updatable = false)
    private Long discountTotal = 0L;

    @Column(name = "tax_category_code", nullable = false, updatable = false)
    private String taxCategoryCode;

    @Column(name = "tax_rate", nullable = false, updatable = false, precision = 7, scale = 6)
    private BigDecimal taxRate;

    /** Extracted VAT contained inside lineTotal in integer piasters. Frozen snapshot. */
    @Column(name = "tax_amount", nullable = false, updatable = false)
    private Long taxAmount;

    /** Net VAT-inclusive line total in integer piasters (= unitPrice * quantity - discountTotal). Frozen snapshot. */
    @Column(name = "line_total", nullable = false, updatable = false)
    private Long lineTotal;

    /** Incremented exclusively by DB trigger trg_shipment_items_counters. */
    @Column(name = "quantity_shipped", nullable = false, insertable = false, updatable = false)
    private Integer quantityShipped = 0;

    @Column(name = "quantity_cancelled", nullable = false)
    private Integer quantityCancelled = 0;

    /** Incremented exclusively by DB trigger trg_return_items_counters. */
    @Column(name = "quantity_returned", nullable = false, insertable = false, updatable = false)
    private Integer quantityReturned = 0;

    @Builder
    public OrderItem(
            Order order,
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
        this.order = order;
        this.variant = variant;
        this.sku = sku;
        this.productTitle = productTitle;
        this.variantTitle = variantTitle;
        this.attributesSnapshot = attributesSnapshot != null ? Map.copyOf(attributesSnapshot) : Map.of();
        this.imageUrl = imageUrl;
        this.unitListPrice = unitListPrice;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.discountTotal = discountTotal != null ? discountTotal : 0L;
        this.taxCategoryCode = taxCategoryCode;
        this.taxRate = taxRate;
        this.taxAmount = taxAmount;
        this.lineTotal = lineTotal;
        this.quantityShipped = 0;
        this.quantityCancelled = 0;
        this.quantityReturned = 0;
    }

    void assignOrder(Order order) {
        this.order = order;
    }

    public void updateQuantityCancelled(Integer quantityCancelled) {
        this.quantityCancelled = quantityCancelled;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        OrderItem other = (OrderItem) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
