package com.ecommerce.catalog.domain.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "category", schema = "catalog")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", nullable = false, unique = true, length = 120)
    private String slug;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToMany(mappedBy = "category", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<CategoryTranslation> translations = new HashSet<>();

    protected Category() {
        // Required by JPA
    }

    private Category(String slug, int sortOrder, Instant now) {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("Category slug must not be blank");
        }
        this.slug = slug.trim().toLowerCase(Locale.ROOT);
        this.active = true;
        this.sortOrder = sortOrder;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static Category create(String slug, String nameAr, String descriptionAr, String nameEn, String descriptionEn, int sortOrder, Instant now) {
        if (nameAr == null || nameAr.isBlank()) {
            throw new IllegalArgumentException("Arabic category name is mandatory");
        }
        Category category = new Category(slug, sortOrder, now);
        category.upsertTranslation("ar", nameAr, descriptionAr);
        if (nameEn != null && !nameEn.isBlank()) {
            category.upsertTranslation("en", nameEn, descriptionEn);
        }
        return category;
    }

    public void updateDetails(String slug, int sortOrder, boolean active, Instant now) {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("Category slug must not be blank");
        }
        this.slug = slug.trim().toLowerCase(Locale.ROOT);
        this.sortOrder = sortOrder;
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void upsertTranslation(String locale, String name, String description) {
        String normalizedLocale = locale.trim().toLowerCase(Locale.ROOT);
        for (CategoryTranslation existing : translations) {
            if (existing.getLocale().equals(normalizedLocale)) {
                existing.update(name, description);
                return;
            }
        }
        translations.add(CategoryTranslation.create(this, normalizedLocale, name, description));
    }

    public void removeTranslation(String locale) {
        String normalizedLocale = locale.trim().toLowerCase(Locale.ROOT);
        if ("ar".equals(normalizedLocale)) {
            throw new IllegalArgumentException("Mandatory Arabic translation cannot be removed");
        }
        translations.removeIf(t -> t.getLocale().equals(normalizedLocale));
    }

    public CategoryTranslation resolveTranslation(String requestedLocale) {
        String target = (requestedLocale == null || requestedLocale.isBlank())
                ? "ar"
                : requestedLocale.trim().toLowerCase(Locale.ROOT);
        return translations.stream()
                .filter(t -> t.getLocale().equals(target))
                .findFirst()
                .orElseGet(() -> translations.stream()
                        .filter(t -> t.getLocale().equals("ar"))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Category missing mandatory Arabic translation: " + slug)));
    }

    public void softDelete(Instant now) {
        this.deletedAt = Objects.requireNonNull(now, "deletedAt is required");
        this.active = false;
        this.updatedAt = now;
    }

    public void setActive(boolean active, Instant now) {
        if (this.deletedAt != null) {
            throw new IllegalStateException("Cannot change status of a soft-deleted category");
        }
        this.active = active;
        this.updatedAt = java.util.Objects.requireNonNull(now, "updatedAt is required");
    }

    public void restore(Instant now) {
        this.deletedAt = null;
        this.active = true;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public boolean isDeleted() { return deletedAt != null; }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public boolean isActive() { return active; }
    public int getSortOrder() { return sortOrder; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public Set<CategoryTranslation> getTranslations() { return Collections.unmodifiableSet(translations); }
}