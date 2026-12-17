package com.ecommerce.catalog.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "brand", schema = "catalog")
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", nullable = false, unique = true, length = 120)
    private String slug;

    @Column(name = "name_ar", nullable = false, length = 160)
    private String nameAr;

    @Column(name = "name_en", length = 160)
    private String nameEn;

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(name = "description_en", columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "website_url", length = 500)
    private String websiteUrl;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected Brand() {
        // Required by JPA
    }

    private Brand(
            String slug,
            String nameAr,
            String nameEn,
            String descriptionAr,
            String descriptionEn,
            String logoUrl,
            String websiteUrl,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        applyFields(slug, nameAr, nameEn, descriptionAr, descriptionEn, logoUrl, websiteUrl, sortOrder, active, now);
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
    }

    public static Brand create(
            String slug,
            String nameAr,
            String nameEn,
            String descriptionAr,
            String descriptionEn,
            String logoUrl,
            String websiteUrl,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        return new Brand(slug, nameAr, nameEn, descriptionAr, descriptionEn, logoUrl, websiteUrl, sortOrder, active, now);
    }

    public void update(
            String slug,
            String nameAr,
            String nameEn,
            String descriptionAr,
            String descriptionEn,
            String logoUrl,
            String websiteUrl,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        applyFields(slug, nameAr, nameEn, descriptionAr, descriptionEn, logoUrl, websiteUrl, sortOrder, active, now);
    }

    private void applyFields(
            String slug,
            String nameAr,
            String nameEn,
            String descriptionAr,
            String descriptionEn,
            String logoUrl,
            String websiteUrl,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("Brand slug must not be blank");
        }
        if (nameAr == null || nameAr.isBlank()) {
            throw new IllegalArgumentException("Arabic brand name is mandatory");
        }
        this.slug = slug.trim().toLowerCase(Locale.ROOT);
        this.nameAr = nameAr.trim();
        this.nameEn = trimOrNull(nameEn);
        this.descriptionAr = trimOrNull(descriptionAr);
        this.descriptionEn = trimOrNull(descriptionEn);
        this.logoUrl = trimOrNull(logoUrl);
        this.websiteUrl = trimOrNull(websiteUrl);
        this.sortOrder = sortOrder;
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void softDelete(Instant now) {
        this.deletedAt = Objects.requireNonNull(now, "deletedAt is required");
        this.active = false;
        this.updatedAt = now;
    }

    public void setActive(boolean active, Instant now) {
        if (this.deletedAt != null) {
            throw new IllegalStateException("Cannot change status of a soft-deleted brand");
        }
        this.active = active;
        this.updatedAt = java.util.Objects.requireNonNull(now, "updatedAt is required");
    }

    public void restore(Instant now) {
        this.deletedAt = null;
        this.active = true;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public String resolveName(String locale) {
        if ("en".equalsIgnoreCase(locale) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return nameAr;
    }

    public String resolveDescription(String locale) {
        if ("en".equalsIgnoreCase(locale) && descriptionEn != null && !descriptionEn.isBlank()) {
            return descriptionEn;
        }
        return descriptionAr;
    }

    public boolean isDeleted() { return deletedAt != null; }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getNameAr() { return nameAr; }
    public String getNameEn() { return nameEn; }
    public String getDescriptionAr() { return descriptionAr; }
    public String getDescriptionEn() { return descriptionEn; }
    public String getLogoUrl() { return logoUrl; }
    public String getWebsiteUrl() { return websiteUrl; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}