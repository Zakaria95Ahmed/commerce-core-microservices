package com.ecommerce.catalog.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "hero_slider", schema = "catalog")
public class HeroSlider {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "badge_ar", length = 120)
    private String badgeAr;

    @Column(name = "badge_en", length = 120)
    private String badgeEn;

    @Column(name = "title_ar", nullable = false, length = 200)
    private String titleAr;

    @Column(name = "title_en", length = 200)
    private String titleEn;

    @Column(name = "subtitle_ar", length = 500)
    private String subtitleAr;

    @Column(name = "subtitle_en", length = 500)
    private String subtitleEn;

    @Column(name = "cta_label_ar", length = 80)
    private String ctaLabelAr;

    @Column(name = "cta_label_en", length = 80)
    private String ctaLabelEn;

    @Column(name = "cta_url", length = 300)
    private String ctaUrl;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "background_color", length = 30)
    private String backgroundColor;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected HeroSlider() {
    }

    private HeroSlider(
            UUID id,
            String badgeAr,
            String badgeEn,
            String titleAr,
            String titleEn,
            String subtitleAr,
            String subtitleEn,
            String ctaLabelAr,
            String ctaLabelEn,
            String ctaUrl,
            String imageUrl,
            String backgroundColor,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        update(
                badgeAr, badgeEn, titleAr, titleEn, subtitleAr, subtitleEn,
                ctaLabelAr, ctaLabelEn, ctaUrl, imageUrl, backgroundColor,
                sortOrder, active, now
        );
    }

    public static HeroSlider create(
            String badgeAr,
            String badgeEn,
            String titleAr,
            String titleEn,
            String subtitleAr,
            String subtitleEn,
            String ctaLabelAr,
            String ctaLabelEn,
            String ctaUrl,
            String imageUrl,
            String backgroundColor,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        return new HeroSlider(
                UUID.randomUUID(), badgeAr, badgeEn, titleAr, titleEn, subtitleAr, subtitleEn,
                ctaLabelAr, ctaLabelEn, ctaUrl, imageUrl, backgroundColor, sortOrder, active, now
        );
    }

    public void update(
            String badgeAr,
            String badgeEn,
            String titleAr,
            String titleEn,
            String subtitleAr,
            String subtitleEn,
            String ctaLabelAr,
            String ctaLabelEn,
            String ctaUrl,
            String imageUrl,
            String backgroundColor,
            int sortOrder,
            boolean active,
            Instant now
    ) {
        if (titleAr == null || titleAr.isBlank()) {
            throw new IllegalArgumentException("titleAr is required");
        }
        this.badgeAr = normalize(badgeAr);
        this.badgeEn = normalize(badgeEn);
        this.titleAr = titleAr.trim();
        this.titleEn = normalize(titleEn);
        this.subtitleAr = normalize(subtitleAr);
        this.subtitleEn = normalize(subtitleEn);
        this.ctaLabelAr = normalize(ctaLabelAr);
        this.ctaLabelEn = normalize(ctaLabelEn);
        this.ctaUrl = normalize(ctaUrl);
        this.imageUrl = normalize(imageUrl);
        this.backgroundColor = normalize(backgroundColor);
        this.sortOrder = sortOrder;
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void setActive(boolean active, Instant now) {
        this.active = active;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public String resolveBadge(String locale) {
        return resolveLocalized(locale, badgeAr, badgeEn);
    }

    public String resolveTitle(String locale) {
        return resolveLocalized(locale, titleAr, titleEn);
    }

    public String resolveSubtitle(String locale) {
        return resolveLocalized(locale, subtitleAr, subtitleEn);
    }

    public String resolveCtaLabel(String locale) {
        return resolveLocalized(locale, ctaLabelAr, ctaLabelEn);
    }

    private static String resolveLocalized(String locale, String ar, String en) {
        if ("en".equalsIgnoreCase(locale) && en != null && !en.isBlank()) {
            return en;
        }
        return ar;
    }

    private static String normalize(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    public UUID getId() { return id; }
    public String getBadgeAr() { return badgeAr; }
    public String getBadgeEn() { return badgeEn; }
    public String getTitleAr() { return titleAr; }
    public String getTitleEn() { return titleEn; }
    public String getSubtitleAr() { return subtitleAr; }
    public String getSubtitleEn() { return subtitleEn; }
    public String getCtaLabelAr() { return ctaLabelAr; }
    public String getCtaLabelEn() { return ctaLabelEn; }
    public String getCtaUrl() { return ctaUrl; }
    public String getImageUrl() { return imageUrl; }
    public String getBackgroundColor() { return backgroundColor; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}