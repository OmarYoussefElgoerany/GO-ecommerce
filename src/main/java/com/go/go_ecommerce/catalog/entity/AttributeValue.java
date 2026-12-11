package com.go.go_ecommerce.catalog.entity;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "attribute_values",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "attribute_values_attribute_id_code_key",
                    columnNames = {"attribute_id", "code"}),
            @UniqueConstraint(
                    name = "attribute_values_attribute_id_id_key",
                    columnNames = {"attribute_id", "id"})
        })
public class AttributeValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attribute_id", nullable = false, updatable = false)
    private Attribute attribute;

    @Setter
    @Column(name = "code", nullable = false)
    private String code;

    @Setter
    @Column(name = "label", nullable = false)
    private String label;

    @Setter
    @Column(name = "label_ar")
    private String labelAr;

    @Setter
    @Column(name = "position", nullable = false)
    private Integer position = 0;

    public AttributeValue(Attribute attribute, String code, String label, String labelAr, Integer position) {
        this.attribute = attribute;
        this.code = code;
        this.label = label;
        this.labelAr = labelAr;
        this.position = position != null ? position : 0;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        AttributeValue other = (AttributeValue) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
