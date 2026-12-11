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
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "categories")
public class Category extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @Setter
    @Column(name = "slug", nullable = false, unique = true)
    private String slug;

    @Setter
    @Column(name = "name", nullable = false)
    private String name;

    @Setter
    @Column(name = "name_ar")
    private String nameAr;

    @Setter
    @Column(name = "description")
    private String description;

    @Setter
    @Column(name = "position", nullable = false)
    private Integer position = 0;

    @Setter
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Builder
    public Category(
            Category parent,
            String slug,
            String name,
            String nameAr,
            String description,
            Integer position,
            boolean active) {
        this.parent = parent;
        this.slug = slug;
        this.name = name;
        this.nameAr = nameAr;
        this.description = description;
        this.position = position != null ? position : 0;
        this.active = active;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Category other = (Category) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
