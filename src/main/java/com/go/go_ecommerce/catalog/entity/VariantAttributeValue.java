package com.go.go_ecommerce.catalog.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "variant_attribute_values")
public class VariantAttributeValue {

    @EmbeddedId
    private VariantAttributeValueId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("variantId")
    @JoinColumn(name = "variant_id", nullable = false, updatable = false)
    private ProductVariant variant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("attributeId")
    @JoinColumn(name = "attribute_id", nullable = false, updatable = false)
    private Attribute attribute;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attribute_value_id", nullable = false)
    private AttributeValue attributeValue;

    public VariantAttributeValue(ProductVariant variant, AttributeValue attributeValue) {
        this.variant = variant;
        this.attributeValue = attributeValue;
        this.product = variant != null ? variant.getProduct() : null;
        this.attribute = attributeValue != null ? attributeValue.getAttribute() : null;
        this.id = new VariantAttributeValueId(
                variant != null ? variant.getId() : null,
                this.attribute != null ? this.attribute.getId() : null);
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        VariantAttributeValue other = (VariantAttributeValue) o;
        return id != null
                && id.getVariantId() != null
                && id.getAttributeId() != null
                && Objects.equals(id, other.getId());
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(id);
    }
}
