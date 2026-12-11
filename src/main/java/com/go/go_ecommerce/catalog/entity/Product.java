package com.go.go_ecommerce.catalog.entity;

import com.go.go_ecommerce.pricing.entity.TaxCategory;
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
import java.time.Instant;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "products")
public class Product extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Setter
    @Column(name = "slug", nullable = false, unique = true)
    private String slug;

    @Setter
    @Column(name = "title", nullable = false)
    private String title;

    @Setter
    @Column(name = "title_ar")
    private String titleAr;

    @Setter
    @Column(name = "description")
    private String description;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tax_category_id", nullable = false)
    private TaxCategory taxCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProductStatus status = ProductStatus.DRAFT;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "specs", nullable = false)
    private Map<String, Object> specs = Map.of();

    @Column(name = "published_at")
    private Instant publishedAt;

    @Builder
    public Product(
            String slug,
            String title,
            String titleAr,
            String description,
            TaxCategory taxCategory,
            ProductStatus status,
            Map<String, Object> specs,
            Instant publishedAt) {
        this.slug = slug;
        this.title = title;
        this.titleAr = titleAr;
        this.description = description;
        this.taxCategory = taxCategory;
        this.status = status != null ? status : ProductStatus.DRAFT;
        this.specs = specs != null ? Map.copyOf(specs) : Map.of();
        this.publishedAt = publishedAt;
    }

    public void setSpecs(Map<String, Object> specs) {
        this.specs = specs != null ? Map.copyOf(specs) : Map.of();
    }

    public void publish(Instant now) {
        if (this.publishedAt == null) {
            this.publishedAt = now;
        }
        this.status = ProductStatus.ACTIVE;
    }

    public void archive() {
        this.status = ProductStatus.ARCHIVED;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Product other = (Product) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
