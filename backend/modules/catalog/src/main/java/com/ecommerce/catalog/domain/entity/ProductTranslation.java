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
@Table(name = "product_translation", schema = "catalog")
public class ProductTranslation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "locale", nullable = false, length = 10)
    private String locale;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "short_description", length = 500)
    private String shortDescription;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "specifications", columnDefinition = "TEXT")
    private String specifications;

    protected ProductTranslation() {
        // Required by JPA
    }

    private ProductTranslation(
            Product product,
            String locale,
            String name,
            String shortDescription,
            String description,
            String specifications
    ) {
        this.product = Objects.requireNonNull(product, "product is required");
        this.locale = Objects.requireNonNull(locale, "locale is required");
        update(name, shortDescription, description, specifications);
    }

    static ProductTranslation create(
            Product product,
            String locale,
            String name,
            String shortDescription,
            String description,
            String specifications
    ) {
        return new ProductTranslation(product, locale, name, shortDescription, description, specifications);
    }

    void update(String name, String shortDescription, String description, String specifications) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product translation name must not be blank");
        }
        this.name = name.trim();
        this.shortDescription = shortDescription == null ? null : shortDescription.trim();
        this.description = description == null ? null : description.trim();
        this.specifications = specifications == null ? null : specifications.trim();
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getLocale() { return locale; }
    public String getName() { return name; }
    public String getShortDescription() { return shortDescription; }
    public String getDescription() { return description; }
    public String getSpecifications() { return specifications; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductTranslation that)) return false;
        return Objects.equals(locale, that.locale)
                && Objects.equals(product != null ? product.getId() : null, that.product != null ? that.product.getId() : null);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locale);
    }
}