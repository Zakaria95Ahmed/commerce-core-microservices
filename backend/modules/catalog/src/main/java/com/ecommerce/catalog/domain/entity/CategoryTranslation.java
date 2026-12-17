package com.ecommerce.catalog.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Objects;

@Entity
@Table(name = "category_translation", schema = "catalog")
public class CategoryTranslation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "locale", nullable = false, length = 10)
    private String locale;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    protected CategoryTranslation() {
        // Required by JPA
    }

    private CategoryTranslation(Category category, String locale, String name, String description) {
        this.category = Objects.requireNonNull(category, "category is required");
        this.locale = Objects.requireNonNull(locale, "locale is required");
        update(name, description);
    }

    static CategoryTranslation create(Category category, String locale, String name, String description) {
        return new CategoryTranslation(category, locale, name, description);
    }

    void update(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category translation name must not be blank");
        }
        this.name = name.trim();
        this.description = description == null ? null : description.trim();
    }

    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public String getLocale() { return locale; }
    public String getName() { return name; }
    public String getDescription() { return description; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CategoryTranslation that)) return false;
        return Objects.equals(locale, that.locale)
                && Objects.equals(category != null ? category.getId() : null, that.category != null ? that.category.getId() : null);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locale);
    }
}