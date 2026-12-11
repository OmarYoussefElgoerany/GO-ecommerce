package com.go.go_ecommerce.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
public class VariantAttributeValueId implements Serializable {

    @Column(name = "variant_id", nullable = false, updatable = false)
    private Long variantId;

    @Column(name = "attribute_id", nullable = false, updatable = false)
    private Long attributeId;

    public VariantAttributeValueId(Long variantId, Long attributeId) {
        this.variantId = variantId;
        this.attributeId = attributeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VariantAttributeValueId other)) return false;
        return Objects.equals(variantId, other.variantId) && Objects.equals(attributeId, other.attributeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(variantId, attributeId);
    }
}
