package com.ecommerce.catalog.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "product_media", schema = "catalog")
public class ProductMedia {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "media_url", nullable = false, length = 500)
    private String mediaUrl;

    @Column(name = "media_kind", nullable = false, length = 20)
    private String mediaKind;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProductMedia() {
    }

    private ProductMedia(UUID id, UUID productId, String mediaUrl, String mediaKind, int sortOrder, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.mediaUrl = Objects.requireNonNull(mediaUrl, "mediaUrl is required").trim();
        this.mediaKind = normalizeKind(mediaKind, this.mediaUrl);
        this.sortOrder = Math.max(0, sortOrder);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static ProductMedia create(UUID productId, String mediaUrl, String mediaKind, int sortOrder, Instant now) {
        return new ProductMedia(UUID.randomUUID(), productId, mediaUrl, mediaKind, sortOrder, now);
    }

    public static String normalizeKind(String rawKind, String url) {
        if (rawKind != null && !rawKind.isBlank()) {
            String upper = rawKind.trim().toUpperCase(Locale.ROOT);
            if ("IMAGE".equals(upper) || "VIDEO".equals(upper) || "AUDIO".equals(upper)) {
                return upper;
            }
        }
        String lowerUrl = url == null ? "" : url.toLowerCase(Locale.ROOT);
        if (lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".webm") || lowerUrl.endsWith(".mov")) {
            return "VIDEO";
        }
        if (lowerUrl.endsWith(".mp3") || lowerUrl.endsWith(".wav") || lowerUrl.endsWith(".ogg")
                || lowerUrl.endsWith(".m4a") || lowerUrl.endsWith(".aac")) {
            return "AUDIO";
        }
        return "IMAGE";
    }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public String getMediaUrl() { return mediaUrl; }
    public String getMediaKind() { return mediaKind; }
    public int getSortOrder() { return sortOrder; }
    public Instant getCreatedAt() { return createdAt; }
}