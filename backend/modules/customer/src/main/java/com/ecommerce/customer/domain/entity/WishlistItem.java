package com.ecommerce.customer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "customer_wishlist",
        schema = "customer",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_customer_wishlist_user_product",
                columnNames = {"user_id", "product_id"}
        )
)
public class WishlistItem {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WishlistItem() {
    }

    private WishlistItem(UUID id, UUID userId, UUID productId, Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.productId = productId;
        this.createdAt = createdAt;
    }

    public static WishlistItem create(UUID userId, UUID productId, Instant now) {
        return new WishlistItem(UUID.randomUUID(), userId, productId, now);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getProductId() {
        return productId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}