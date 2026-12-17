package com.ecommerce.identity.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "password_reset_token", schema = "identity")
public class PasswordResetToken {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 128)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    protected PasswordResetToken() {
        // Required by JPA
    }

    private PasswordResetToken(
            UUID id,
            AppUser user,
            String tokenHash,
            Instant expiresAt,
            Instant createdAt,
            String ipAddress
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.user = Objects.requireNonNull(user, "user is required");
        if (tokenHash == null || tokenHash.isBlank()) {
            throw new IllegalArgumentException("tokenHash must not be blank");
        }
        this.tokenHash = tokenHash;
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.ipAddress = ipAddress;
    }

    public static PasswordResetToken issue(
            AppUser user,
            String tokenHash,
            Instant expiresAt,
            Instant now,
            String ipAddress
    ) {
        return new PasswordResetToken(UUID.randomUUID(), user, tokenHash, expiresAt, now, ipAddress);
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public void markUsed(Instant now) {
        this.usedAt = Objects.requireNonNull(now, "usedAt is required");
    }

    public UUID getId() { return id; }
    public AppUser getUser() { return user; }
    public String getTokenHash() { return tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public String getIpAddress() { return ipAddress; }
}