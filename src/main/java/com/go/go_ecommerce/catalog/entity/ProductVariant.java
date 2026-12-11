package com.go.go_ecommerce.catalog.entity;

import com.go.go_ecommerce.shared.entity.AuditableEntity;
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
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "product_variants",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "product_variants_product_id_id_key",
                    columnNames = {"product_id", "id"}),
            @UniqueConstraint(
                    name = "uq_variant_option_signature",
                    columnNames = {"product_id", "option_signature"})
        })
public class ProductVariant extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @Setter
    @Column(name = "sku", nullable = false, unique = true)
    private String sku;

    @Setter
    @Column(name = "barcode", unique = true)
    private String barcode;

    @Setter
    @Column(name = "title", nullable = false)
    private String title;

    /**
     * Trigger-maintained canonical signature (trg_vav_option_signature); never written by JPA.
     */
    @Column(name = "option_signature", insertable = false, updatable = false)
    private String optionSignature;

    /**
     * Selling price in integer piasters (1 EGP = 100 pt), VAT-inclusive.
     */
    @Setter
    @Column(name = "price_amount", nullable = false)
    private Long priceAmount;

    /**
     * Optional compare-at list price in integer piasters (> priceAmount).
     */
    @Setter
    @Column(name = "compare_at_amount")
    private Long compareAtAmount;

    @Setter
    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "EGP";

    @Setter
    @Column(name = "weight_grams")
    private Integer weightGrams;

    @Setter
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Builder
    public ProductVariant(
            Product product,
            String sku,
            String barcode,
            String title,
            Long priceAmount,
            Long compareAtAmount,
            String currency,
            Integer weightGrams,
            boolean active) {
        this.product = product;
        this.sku = sku;
        this.barcode = barcode;
        this.title = title;
        this.priceAmount = priceAmount;
        this.compareAtAmount = compareAtAmount;
        this.currency = currency != null ? currency : "EGP";
        this.weightGrams = weightGrams;
        this.active = active;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        ProductVariant other = (ProductVariant) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
