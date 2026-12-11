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
public class ProductAttributeId implements Serializable {

    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;

    @Column(name = "attribute_id", nullable = false, updatable = false)
    private Long attributeId;

    public ProductAttributeId(Long productId, Long attributeId) {
        this.productId = productId;
        this.attributeId = attributeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductAttributeId other)) return false;
        return Objects.equals(productId, other.productId) && Objects.equals(attributeId, other.attributeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, attributeId);
    }
}
