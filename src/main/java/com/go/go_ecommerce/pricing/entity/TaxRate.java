package com.go.go_ecommerce.pricing.entity;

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
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "tax_rates")
public class TaxRate extends CreatedAtEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tax_category_id", nullable = false, updatable = false)
    private TaxCategory taxCategory;

    @Column(name = "country_code", nullable = false, updatable = false, length = 2)
    private String countryCode = "EG";

    @Column(name = "name", nullable = false, updatable = false)
    private String name;

    @Column(name = "rate", nullable = false, updatable = false, precision = 7, scale = 6)
    private BigDecimal rate;

    @Column(name = "valid_from", nullable = false, updatable = false)
    private Instant validFrom;

    @Column(name = "valid_to")
    private Instant validTo;

    public TaxRate(
            TaxCategory taxCategory,
            String countryCode,
            String name,
            BigDecimal rate,
            Instant validFrom,
            Instant validTo) {
        this.taxCategory = taxCategory;
        this.countryCode = countryCode != null ? countryCode : "EG";
        this.name = name;
        this.rate = rate;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    public void closeWindow(Instant validTo) {
        this.validTo = validTo;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        TaxRate other = (TaxRate) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
