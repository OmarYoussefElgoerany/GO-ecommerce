package com.go.go_ecommerce.pricing.entity;

import com.go.go_ecommerce.shared.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "promotions")
public class Promotion extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, columnDefinition = "citext")
    private String code;

    @Setter
    @Column(name = "description")
    private String description;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private PromotionType type;

    /**
     * Polymorphic unit: basis points (1..10000) when PERCENTAGE, piasters when FIXED_AMOUNT, 0 when FREE_SHIPPING.
     */
    @Setter
    @Column(name = "value", nullable = false)
    private Long value;

    /**
     * Stored in integer piasters (VAT-inclusive).
     */
    @Setter
    @Column(name = "min_subtotal_amount", nullable = false)
    private Long minSubtotalAmount = 0L;

    @Setter
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Setter
    @Column(name = "ends_at")
    private Instant endsAt;

    @Setter
    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Setter
    @Column(name = "per_user_limit", nullable = false)
    private Integer perUserLimit = 1;

    @Column(name = "times_used", nullable = false)
    private Integer timesUsed = 0;

    @Setter
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Builder
    public Promotion(
            String code,
            String description,
            PromotionType type,
            Long value,
            Long minSubtotalAmount,
            Instant startsAt,
            Instant endsAt,
            Integer usageLimit,
            Integer perUserLimit,
            boolean active) {
        this.code = code;
        this.description = description;
        this.type = type;
        this.value = value;
        this.minSubtotalAmount = minSubtotalAmount != null ? minSubtotalAmount : 0L;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.usageLimit = usageLimit;
        this.perUserLimit = perUserLimit != null ? perUserLimit : 1;
        this.timesUsed = 0;
        this.active = active;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Promotion other = (Promotion) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
