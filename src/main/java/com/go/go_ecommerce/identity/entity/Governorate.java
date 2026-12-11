package com.go.go_ecommerce.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Immutable;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Immutable
@Entity
@Table(name = "governorates")
public class Governorate {

    @Id
    @Column(name = "code", nullable = false, updatable = false)
    private String code;

    @Column(name = "name_en", nullable = false, unique = true, updatable = false)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, unique = true, updatable = false)
    private String nameAr;

    public Governorate(String code, String nameEn, String nameAr) {
        this.code = code;
        this.nameEn = nameEn;
        this.nameAr = nameAr;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Governorate other = (Governorate) o;
        return Objects.equals(code, other.getCode());
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(code);
    }
}
