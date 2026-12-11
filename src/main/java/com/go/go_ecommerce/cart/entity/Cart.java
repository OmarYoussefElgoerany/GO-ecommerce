package com.go.go_ecommerce.cart.entity;

import com.go.go_ecommerce.catalog.entity.ProductVariant;
import com.go.go_ecommerce.identity.entity.User;
import com.go.go_ecommerce.shared.entity.AuditableEntity;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "carts")
public class Cart extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Generated(event = EventType.INSERT)
    @Column(name = "public_id", nullable = false, unique = true, insertable = false, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "guest_token", unique = true)
    private UUID guestToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CartStatus status = CartStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "merged_into_cart_id")
    private Cart mergedIntoCart;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "EGP";

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Getter(AccessLevel.NONE)
    @OneToMany(
            mappedBy = "cart",
            cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE},
            orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    public static Cart forUser(User user, String currency) {
        Cart cart = new Cart();
        cart.user = user;
        cart.currency = currency != null ? currency : "EGP";
        cart.status = CartStatus.ACTIVE;
        return cart;
    }

    public static Cart forGuest(UUID guestToken, String currency, Instant expiresAt) {
        Cart cart = new Cart();
        cart.guestToken = guestToken;
        cart.currency = currency != null ? currency : "EGP";
        cart.expiresAt = expiresAt;
        cart.status = CartStatus.ACTIVE;
        return cart;
    }

    public List<CartItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public CartItem addOrSetItem(ProductVariant variant, Integer quantity) {
        for (CartItem existing : items) {
            if (Objects.equals(existing.getVariant(), variant)) {
                existing.changeQuantity(quantity);
                return existing;
            }
        }
        CartItem created = new CartItem(this, variant, quantity);
        items.add(created);
        return created;
    }

    public boolean removeItem(ProductVariant variant) {
        return items.removeIf(item -> Objects.equals(item.getVariant(), variant));
    }

    public void clearItems() {
        items.clear();
    }

    public void markConverted() {
        this.status = CartStatus.CONVERTED;
    }

    public void markAbandoned() {
        this.status = CartStatus.ABANDONED;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Cart other = (Cart) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
