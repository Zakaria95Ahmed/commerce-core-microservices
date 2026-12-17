package com.ecommerce.identity.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

@Entity
@Table(name = "permission", schema = "identity")
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    @Column(name = "description_ar", nullable = false, length = 255)
    private String descriptionAr;

    @Column(name = "description_en", nullable = false, length = 255)
    private String descriptionEn;

    protected Permission() {
        // Required by JPA
    }

    private Permission(String code, String descriptionAr, String descriptionEn) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Permission code must not be blank");
        }
        this.code = code.trim();
        this.descriptionAr = Objects.requireNonNull(descriptionAr, "descriptionAr is required");
        this.descriptionEn = Objects.requireNonNull(descriptionEn, "descriptionEn is required");
    }

    public static Permission create(String code, String descriptionAr, String descriptionEn) {
        return new Permission(code, descriptionAr, descriptionEn);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getDescriptionAr() {
        return descriptionAr;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Permission that)) return false;
        return Objects.equals(code, that.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }
}