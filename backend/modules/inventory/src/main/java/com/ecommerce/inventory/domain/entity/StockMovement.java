package com.ecommerce.inventory.domain.entity;

import com.ecommerce.inventory.domain.model.StockMovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "stock_movement", schema = "inventory")
public class StockMovement {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "sku", nullable = false, length = 80)
    private String sku;

    @Column(name = "product_name_ar", nullable = false, length = 200)
    private String productNameAr;

    @Column(name = "product_name_en", length = 200)
    private String productNameEn;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private StockMovementType movementType;

    @Column(name = "quantity_delta", nullable = false)
    private int quantityDelta;

    @Column(name = "balance_after", nullable = false)
    private int balanceAfter;

    @Column(name = "reference_code", length = 120)
    private String referenceCode;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StockMovement() {
        // Required by JPA
    }

    private StockMovement(
            UUID id,
            UUID productId,
            String sku,
            String productNameAr,
            String productNameEn,
            StockMovementType movementType,
            int quantityDelta,
            int balanceAfter,
            String referenceCode,
            String note,
            String createdBy,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.sku = Objects.requireNonNull(sku, "sku is required");
        this.productNameAr = Objects.requireNonNull(productNameAr, "productNameAr is required");
        this.productNameEn = productNameEn;
        this.movementType = Objects.requireNonNull(movementType, "movementType is required");
        this.quantityDelta = quantityDelta;
        this.balanceAfter = balanceAfter;
        this.referenceCode = trimOrNull(referenceCode);
        this.note = trimOrNull(note);
        this.createdBy = (createdBy == null || createdBy.isBlank()) ? "system" : createdBy.trim();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static StockMovement create(
            UUID productId,
            String sku,
            String productNameAr,
            String productNameEn,
            StockMovementType movementType,
            int quantityDelta,
            int balanceAfter,
            String referenceCode,
            String note,
            String createdBy,
            Instant now
    ) {
        return new StockMovement(
                UUID.randomUUID(),
                productId,
                sku,
                productNameAr,
                productNameEn,
                movementType,
                quantityDelta,
                balanceAfter,
                referenceCode,
                note,
                createdBy,
                now
        );
    }

    public String resolveProductName(String locale) {
        if ("en".equalsIgnoreCase(locale) && productNameEn != null && !productNameEn.isBlank()) {
            return productNameEn;
        }
        return productNameAr;
    }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getProductNameAr() { return productNameAr; }
    public String getProductNameEn() { return productNameEn; }
    public StockMovementType getMovementType() { return movementType; }
    public int getQuantityDelta() { return quantityDelta; }
    public int getBalanceAfter() { return balanceAfter; }
    public String getReferenceCode() { return referenceCode; }
    public String getNote() { return note; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}