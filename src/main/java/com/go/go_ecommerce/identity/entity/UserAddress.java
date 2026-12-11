package com.go.go_ecommerce.identity.entity;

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
@Table(name = "user_addresses")
public class UserAddress extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Setter
    @Column(name = "label")
    private String label;

    @Setter
    @Column(name = "recipient_name", nullable = false)
    private String recipientName;

    @Setter
    @Column(name = "phone", nullable = false, columnDefinition = "eg_mobile")
    private String phone;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "governorate_code", nullable = false)
    private Governorate governorate;

    @Setter
    @Column(name = "city", nullable = false)
    private String city;

    @Setter
    @Column(name = "district")
    private String district;

    @Setter
    @Column(name = "street", nullable = false)
    private String street;

    @Setter
    @Column(name = "building", nullable = false)
    private String building;

    @Setter
    @Column(name = "floor")
    private String floor;

    @Setter
    @Column(name = "apartment")
    private String apartment;

    @Setter
    @Column(name = "landmark")
    private String landmark;

    @Setter
    @Column(name = "postal_code")
    private String postalCode;

    @Setter
    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress = false;

    @Builder
    public UserAddress(
            User user,
            String label,
            String recipientName,
            String phone,
            Governorate governorate,
            String city,
            String district,
            String street,
            String building,
            String floor,
            String apartment,
            String landmark,
            String postalCode,
            boolean defaultAddress) {
        this.user = user;
        this.label = label;
        this.recipientName = recipientName;
        this.phone = phone;
        this.governorate = governorate;
        this.city = city;
        this.district = district;
        this.street = street;
        this.building = building;
        this.floor = floor;
        this.apartment = apartment;
        this.landmark = landmark;
        this.postalCode = postalCode;
        this.defaultAddress = defaultAddress;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        UserAddress other = (UserAddress) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
