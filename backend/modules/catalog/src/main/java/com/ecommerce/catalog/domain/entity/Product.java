package com.ecommerce.catalog.domain.entity;

import com.ecommerce.sharedkernel.money.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "product", schema = "catalog")
public class Product {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "sku", nullable = false, unique = true, length = 80)
    private String sku;

    @Column(name = "slug", nullable = false, unique = true, length = 160)
    private String slug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @Column(name = "original_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal originalPrice;

    @Column(name = "promo_price", precision = 19, scale = 4)
    private BigDecimal promoPrice;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "on_promo", nullable = false)
    private boolean onPromo;

    @Column(name = "in_stock", nullable = false)
    private boolean inStock;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "primary_image_url", length = 500)
    private String primaryImageUrl;

    @Column(name = "flag_best_deal", nullable = false)
    private boolean flagBestDeal;

    @Column(name = "flag_ad_one", nullable = false)
    private boolean flagAdOne;

    @Column(name = "flag_featured", nullable = false)
    private boolean flagFeatured;

    @Column(name = "flag_trending", nullable = false)
    private boolean flagTrending;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<ProductTranslation> translations = new HashSet<>();

    protected Product() {
        // Required by JPA
    }

    private Product(
            UUID id,
            String sku,
            String slug,
            Category category,
            Money price,
            Money promo,
            int stockQuantity,
            String primaryImageUrl,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.sku = requireNonBlank(sku, "sku").toUpperCase(Locale.ROOT);
        this.slug = requireNonBlank(slug, "slug").toLowerCase(Locale.ROOT);
        this.category = Objects.requireNonNull(category, "category is required");
        this.primaryImageUrl = primaryImageUrl == null ? null : primaryImageUrl.trim();
        this.active = true;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
        updatePricing(price, promo, now);
        updateStockQuantity(stockQuantity, now);
    }

    public static Product create(
            String sku,
            String slug,
            Category category,
            String nameAr,
            String shortDescriptionAr,
            String descriptionAr,
            String specificationsAr,
            Money originalPrice,
            Money promoPrice,
            int stockQuantity,
            String primaryImageUrl,
            Instant now
    ) {
        if (nameAr == null || nameAr.isBlank()) {
            throw new IllegalArgumentException("Arabic product name is mandatory");
        }
        Product product = new Product(
                UUID.randomUUID(),
                sku,
                slug,
                category,
                originalPrice,
                promoPrice,
                stockQuantity,
                primaryImageUrl,
                now
        );
        product.upsertTranslation("ar", nameAr, shortDescriptionAr, descriptionAr, specificationsAr);
        return product;
    }

    public void upsertTranslation(
            String locale,
            String name,
            String shortDescription,
            String description,
            String specifications
    ) {
        String normalizedLocale = requireNonBlank(locale, "locale").toLowerCase(Locale.ROOT);
        for (ProductTranslation existing : translations) {
            if (existing.getLocale().equals(normalizedLocale)) {
                existing.update(name, shortDescription, description, specifications);
                return;
            }
        }
        translations.add(ProductTranslation.create(this, normalizedLocale, name, shortDescription, description, specifications));
    }

    public ProductTranslation resolveTranslation(String requestedLocale) {
        String target = (requestedLocale == null || requestedLocale.isBlank())
                ? "ar"
                : requestedLocale.trim().toLowerCase(Locale.ROOT);
        return translations.stream()
                .filter(t -> t.getLocale().equals(target))
                .findFirst()
                .orElseGet(() -> translations.stream()
                        .filter(t -> t.getLocale().equals("ar"))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Product missing mandatory Arabic translation: " + sku)));
    }

    public void updatePricing(Money newOriginalPrice, Money newPromoPrice, Instant now) {
        Objects.requireNonNull(newOriginalPrice, "originalPrice is required");
        if (newOriginalPrice.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Original price must be greater than zero");
        }
        Money normalizedOriginal = newOriginalPrice.normalizeForStorage();
        this.originalPrice = normalizedOriginal.amount();
        this.currencyCode = normalizedOriginal.currencyCode();

        if (newPromoPrice != null) {
            if (!newPromoPrice.currencyCode().equals(this.currencyCode)) {
                throw new IllegalArgumentException("Promo price currency must match original price currency");
            }
            if (newPromoPrice.amount().compareTo(BigDecimal.ZERO) <= 0
                    || newPromoPrice.amount().compareTo(this.originalPrice) >= 0) {
                throw new IllegalArgumentException("Promo price must be positive and strictly less than original price");
            }
            this.promoPrice = newPromoPrice.normalizeForStorage().amount();
            this.onPromo = true;
        } else {
            this.promoPrice = null;
            this.onPromo = false;
        }
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void updateStockQuantity(int quantity, Instant now) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative");
        }
        this.stockQuantity = quantity;
        this.inStock = quantity > 0;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void updateFlags(boolean bestDeal, boolean adOne, boolean featured, boolean trending, Instant now) {
        if (isDeleted()) {
            throw new IllegalStateException("Cannot update homepage flags on a soft-deleted product");
        }
        this.flagBestDeal = bestDeal;
        this.flagAdOne = adOne;
        this.flagFeatured = featured;
        this.flagTrending = trending;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void changeCategory(Category newCategory, Instant now) {
        this.category = Objects.requireNonNull(newCategory, "category is required");
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void changeBrand(Brand newBrand, Instant now) {
        this.brand = newBrand;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void changePrimaryImage(String imageUrl, Instant now) {
        this.primaryImageUrl = imageUrl == null ? null : imageUrl.trim();
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void setActive(boolean active, Instant now) {
        if (this.deletedAt != null) {
            throw new IllegalStateException("Cannot change status of a soft-deleted product");
        }
        this.active = active;
        this.updatedAt = java.util.Objects.requireNonNull(now, "updatedAt is required");
    }

    public void softDelete(Instant now) {
        this.deletedAt = Objects.requireNonNull(now, "deletedAt is required");
        this.active = false;
        this.flagBestDeal = false;
        this.flagAdOne = false;
        this.flagFeatured = false;
        this.flagTrending = false;
        this.updatedAt = now;
    }

    public void restore(Instant now) {
        this.deletedAt = null;
        this.active = true;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public Money originalPriceMoney() {
        return Money.of(originalPrice, currencyCode);
    }

    public Money promoPriceMoney() {
        return promoPrice == null ? null : Money.of(promoPrice, currencyCode);
    }

    public Money effectivePriceMoney() {
        return (onPromo && promoPrice != null) ? promoPriceMoney() : originalPriceMoney();
    }

    public UUID getId() { return id; }
    public String getSku() { return sku; }
    public String getSlug() { return slug; }
    public Category getCategory() { return category; }
    public Brand getBrand() { return brand; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public BigDecimal getPromoPrice() { return promoPrice; }
    public String getCurrencyCode() { return currencyCode; }
    public boolean isOnPromo() { return onPromo; }
    public boolean isInStock() { return inStock; }
    public int getStockQuantity() { return stockQuantity; }
    public String getPrimaryImageUrl() { return primaryImageUrl; }
    public boolean isFlagBestDeal() { return flagBestDeal; }
    public boolean isFlagAdOne() { return flagAdOne; }
    public boolean isFlagFeatured() { return flagFeatured; }
    public boolean isFlagTrending() { return flagTrending; }
    public boolean isActive() { return active; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public Set<ProductTranslation> getTranslations() { return Collections.unmodifiableSet(translations); }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}