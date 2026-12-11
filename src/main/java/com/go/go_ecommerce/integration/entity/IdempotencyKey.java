package com.go.go_ecommerce.integration.entity;

import com.go.go_ecommerce.shared.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.Hibernate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "idempotency_keys",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "idempotency_keys_scope_key_key",
                        columnNames = {"scope", "key"}))
public class IdempotencyKey extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "scope", nullable = false, updatable = false)
    private String scope;

    @Column(name = "key", nullable = false, updatable = false)
    private String key;

    @Column(name = "user_id", updatable = false)
    private Long userId;

    @Column(name = "request_hash", nullable = false, updatable = false)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private IdempotencyStatus status = IdempotencyStatus.IN_PROGRESS;

    @Column(name = "response_code")
    private Integer responseCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "response_body")
    private JsonNode responseBody;

    @Column(name = "locked_until", nullable = false)
    private Instant lockedUntil;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Builder
    public IdempotencyKey(
            String scope, String key, Long userId, String requestHash, Instant lockedUntil, Instant expiresAt) {
        this.scope = scope;
        this.key = key;
        this.userId = userId;
        this.requestHash = requestHash;
        this.lockedUntil = lockedUntil;
        this.expiresAt = expiresAt;
        this.status = IdempotencyStatus.IN_PROGRESS;
    }

    public void markCompleted(Integer responseCode, JsonNode responseBody) {
        this.status = IdempotencyStatus.COMPLETED;
        this.responseCode = responseCode;
        this.responseBody = responseBody;
    }

    public void markFailed(Integer responseCode, JsonNode responseBody) {
        this.status = IdempotencyStatus.FAILED;
        this.responseCode = responseCode;
        this.responseBody = responseBody;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        IdempotencyKey other = (IdempotencyKey) o;
        return id != null && id.equals(other.getId());
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
