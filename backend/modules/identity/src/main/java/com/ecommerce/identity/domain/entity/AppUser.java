package com.ecommerce.identity.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "app_user", schema = "identity")
public class AppUser {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "username", nullable = false, unique = true, length = 80)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "preferred_locale", nullable = false, length = 10)
    private String preferredLocale;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_role",
            schema = "identity",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    protected AppUser() {
        // Required by JPA
    }

    private AppUser(
            UUID id,
            String username,
            String email,
            String fullName,
            String passwordHash,
            String preferredLocale,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.username = requireNonBlank(username, "username").toLowerCase(Locale.ROOT);
        this.email = requireNonBlank(email, "email").toLowerCase(Locale.ROOT);
        this.fullName = requireNonBlank(fullName, "fullName");
        this.passwordHash = requireNonBlank(passwordHash, "passwordHash");
        this.preferredLocale = (preferredLocale == null || preferredLocale.isBlank()) ? "ar" : preferredLocale.trim().toLowerCase(Locale.ROOT);
        this.active = true;
        this.failedLoginAttempts = 0;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static AppUser create(
            String username,
            String email,
            String fullName,
            String passwordHash,
            String preferredLocale,
            Instant now
    ) {
        return new AppUser(UUID.randomUUID(), username, email, fullName, passwordHash, preferredLocale, now);
    }

    public void assignRole(Role role) {
        this.roles.add(Objects.requireNonNull(role, "role must not be null"));
    }

    public void removeRole(Role role) {
        this.roles.remove(role);
    }

    public void replaceRoles(Collection<Role> newRoles, Instant now) {
        if (newRoles == null || newRoles.isEmpty()) {
            throw new IllegalArgumentException("User must have at least one role");
        }
        this.roles.clear();
        this.roles.addAll(newRoles);
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public void recordFailedLogin(Instant now, int maxAttempts, long lockMinutes) {
        this.failedLoginAttempts++;
        this.updatedAt = now;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = now.plus(lockMinutes, ChronoUnit.MINUTES);
        }
    }

    public void recordSuccessfulLogin(Instant now) {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
    }

    public void changePasswordHash(String newPasswordHash, Instant now) {
        this.passwordHash = requireNonBlank(newPasswordHash, "newPasswordHash");
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        this.active = false;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        this.active = true;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.updatedAt = now;
    }

    public Set<String> resolveEffectivePermissions(Collection<UserPermissionOverride> overrides) {
        if (!this.active) {
            return Set.of();
        }
        Set<String> effective = new HashSet<>();
        for (Role role : this.roles) {
            for (Permission permission : role.getPermissions()) {
                effective.add(permission.getCode());
            }
        }
        if (overrides != null) {
            for (UserPermissionOverride override : overrides) {
                if (override.getEffect() == UserPermissionOverride.Effect.ALLOW) {
                    effective.add(override.getPermission().getCode());
                }
            }
            for (UserPermissionOverride override : overrides) {
                if (override.getEffect() == UserPermissionOverride.Effect.DENY) {
                    effective.remove(override.getPermission().getCode());
                }
            }
        }
        return Collections.unmodifiableSet(effective);
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isActive() { return active; }
    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public Instant getLockedUntil() { return lockedUntil; }
    public String getPreferredLocale() { return preferredLocale; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Set<Role> getRoles() { return Collections.unmodifiableSet(roles); }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}