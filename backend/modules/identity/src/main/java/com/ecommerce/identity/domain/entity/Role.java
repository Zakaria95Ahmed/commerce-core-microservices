package com.ecommerce.identity.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "role", schema = "identity")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name_ar", nullable = false, length = 120)
    private String nameAr;

    @Column(name = "name_en", nullable = false, length = 120)
    private String nameEn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "role_permission",
            schema = "identity",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    private Set<Permission> permissions = new HashSet<>();

    protected Role() {
        // Required by JPA
    }

    private Role(String code, String nameAr, String nameEn, Instant createdAt) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Role code must not be blank");
        }
        this.code = code.trim().toUpperCase();
        this.nameAr = Objects.requireNonNull(nameAr, "nameAr is required");
        this.nameEn = Objects.requireNonNull(nameEn, "nameEn is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static Role create(String code, String nameAr, String nameEn, Instant createdAt) {
        return new Role(code, nameAr, nameEn, createdAt);
    }

    public void grantPermission(Permission permission) {
        this.permissions.add(Objects.requireNonNull(permission, "permission must not be null"));
    }

    public void revokePermission(Permission permission) {
        this.permissions.remove(permission);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getNameAr() {
        return nameAr;
    }

    public String getNameEn() {
        return nameEn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<Permission> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Role that)) return false;
        return Objects.equals(code, that.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }
}