package com.ecommerce.identity.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_permission_override", schema = "identity")
public class UserPermissionOverride {

    public enum Effect {
        ALLOW,
        DENY
    }

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;

    @Enumerated(EnumType.STRING)
    @Column(name = "effect", nullable = false, length = 16)
    private Effect effect;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected UserPermissionOverride() {
        // Required by JPA
    }

    private UserPermissionOverride(
            UUID id,
            AppUser user,
            Permission permission,
            Effect effect,
            String reason,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.user = Objects.requireNonNull(user, "user is required");
        this.permission = Objects.requireNonNull(permission, "permission is required");
        this.effect = Objects.requireNonNull(effect, "effect is required");
        this.reason = reason;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static UserPermissionOverride create(
            AppUser user,
            Permission permission,
            Effect effect,
            String reason,
            Instant createdAt
    ) {
        return new UserPermissionOverride(UUID.randomUUID(), user, permission, effect, reason, createdAt);
    }

    public void update(Effect effect, String reason) {
        this.effect = Objects.requireNonNull(effect, "effect is required");
        this.reason = (reason == null || reason.isBlank()) ? null : reason.trim();
    }

    public UUID getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public Permission getPermission() {
        return permission;
    }

    public Effect getEffect() {
        return effect;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}