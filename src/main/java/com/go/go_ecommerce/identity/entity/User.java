package com.go.go_ecommerce.identity.entity;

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
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
public class User extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Generated(event = EventType.INSERT)
    @Column(name = "public_id", nullable = false, unique = true, insertable = false, updatable = false)
    private UUID publicId;

    @Column(name = "email", nullable = false, unique = true, columnDefinition = "citext")
    private String email;

    @Setter
    @Column(name = "phone", unique = true, columnDefinition = "eg_mobile")
    private String phone;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Setter
    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Setter
    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserRole role = UserRole.CUSTOMER;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status = UserStatus.PENDING_VERIFICATION;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "phone_verified_at")
    private Instant phoneVerifiedAt;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Builder
    public User(
            String email,
            String phone,
            String passwordHash,
            String firstName,
            String lastName,
            UserRole role,
            UserStatus status) {
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role != null ? role : UserRole.CUSTOMER;
        this.status = status != null ? status : UserStatus.PENDING_VERIFICATION;
    }

    public void changeEmail(String newEmail) {
        this.email = newEmail;
        this.emailVerifiedAt = null;
    }

    public void changePhone(String newPhone) {
        this.phone = newPhone;
        this.phoneVerifiedAt = null;
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    public void markEmailVerified(Instant verifiedAt) {
        this.emailVerifiedAt = verifiedAt;
        if (this.status == UserStatus.PENDING_VERIFICATION) {
            this.status = UserStatus.ACTIVE;
        }
    }

    public void markPhoneVerified(Instant verifiedAt) {
        this.phoneVerifiedAt = verifiedAt;
    }

    public void recordLogin(Instant loginAt) {
        this.lastLoginAt = loginAt;
    }

    public void changeStatus(UserStatus newStatus) {
        this.status = newStatus;
    }

    public void changeRole(UserRole newRole) {
        this.role = newRole;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        User other = (User) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
