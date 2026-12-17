package com.ecommerce.catalog.domain.entity;

import com.ecommerce.catalog.domain.model.ProductReviewStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "product_review",
        schema = "catalog",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_product_review_product_user",
                columnNames = {"product_id", "user_id"}
        )
)
public class ProductReview {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "author_name", nullable = false, length = 160)
    private String authorName;

    @Column(name = "rating", nullable = false)
    private int rating;

    @Column(name = "title", length = 160)
    private String title;

    @Column(name = "comment", nullable = false, columnDefinition = "TEXT")
    private String comment;

    @Column(name = "verified_purchase", nullable = false)
    private boolean verifiedPurchase;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductReviewStatus status;

    @Column(name = "admin_reply", columnDefinition = "TEXT")
    private String adminReply;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProductReview() {
    }

    private ProductReview(
            UUID id,
            UUID productId,
            UUID userId,
            String authorName,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase,
            ProductReviewStatus status,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.authorName = requireNonBlank(authorName, "authorName");
        this.rating = validateRating(rating);
        this.title = normalizeNullable(title);
        this.comment = requireNonBlank(comment, "comment");
        this.verifiedPurchase = verifiedPurchase;
        this.status = Objects.requireNonNull(status, "status is required");
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static ProductReview create(
            UUID productId,
            UUID userId,
            String authorName,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase,
            Instant now
    ) {
        return new ProductReview(
                UUID.randomUUID(),
                productId,
                userId,
                authorName,
                rating,
                title,
                comment,
                verifiedPurchase,
                ProductReviewStatus.APPROVED,
                now
        );
    }

    public void updateCustomerSubmission(
            String authorName,
            int rating,
            String title,
            String comment,
            boolean verifiedPurchase,
            Instant now
    ) {
        this.authorName = requireNonBlank(authorName, "authorName");
        this.rating = validateRating(rating);
        this.title = normalizeNullable(title);
        this.comment = requireNonBlank(comment, "comment");
        this.verifiedPurchase = this.verifiedPurchase || verifiedPurchase;
        if (this.status == ProductReviewStatus.HIDDEN) {
            this.status = ProductReviewStatus.PENDING;
        }
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void moderate(ProductReviewStatus newStatus, String adminReply, Instant now) {
        this.status = Objects.requireNonNull(newStatus, "status is required");
        this.adminReply = normalizeNullable(adminReply);
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public UUID getUserId() { return userId; }
    public String getAuthorName() { return authorName; }
    public int getRating() { return rating; }
    public String getTitle() { return title; }
    public String getComment() { return comment; }
    public boolean isVerifiedPurchase() { return verifiedPurchase; }
    public ProductReviewStatus getStatus() { return status; }
    public String getAdminReply() { return adminReply; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    private static int validateRating(int value) {
        if (value < 1 || value > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        return value;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    private static String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}