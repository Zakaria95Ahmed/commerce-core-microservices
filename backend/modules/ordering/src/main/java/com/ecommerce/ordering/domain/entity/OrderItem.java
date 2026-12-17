package com.ecommerce.ordering.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "order_item", schema = "ordering")
public class OrderItem {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "sku", nullable = false, length = 80)
    private String sku;

    @Column(name = "product_slug", nullable = false, length = 160)
    private String productSlug;

    @Column(name = "product_name_ar", nullable = false, length = 200)
    private String productNameAr;

    @Column(name = "product_name_en", length = 200)
    private String productNameEn;

    @Column(name = "primary_image_url", length = 500)
    private String primaryImageUrl;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal;

    protected OrderItem() {
        // Required by JPA
    }

    private OrderItem(
            UUID id,
            CustomerOrder order,
            UUID productId,
            String sku,
            String productSlug,
            String productNameAr,
            String productNameEn,
            String primaryImageUrl,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.order = Objects.requireNonNull(order, "order is required");
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.sku = Objects.requireNonNull(sku, "sku is required");
        this.productSlug = Objects.requireNonNull(productSlug, "productSlug is required");
        this.productNameAr = Objects.requireNonNull(productNameAr, "productNameAr is required");
        this.productNameEn = productNameEn;
        this.primaryImageUrl = primaryImageUrl;
        this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice is required");
        this.quantity = quantity;
        this.lineTotal = Objects.requireNonNull(lineTotal, "lineTotal is required");
    }

    static OrderItem create(
            CustomerOrder order,
            UUID productId,
            String sku,
            String productSlug,
            String productNameAr,
            String productNameEn,
            String primaryImageUrl,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
        return new OrderItem(
                UUID.randomUUID(),
                order,
                productId,
                sku,
                productSlug,
                productNameAr,
                productNameEn,
                primaryImageUrl,
                unitPrice,
                quantity,
                lineTotal
        );
    }

    public String resolveName(String locale) {
        if ("en".equalsIgnoreCase(locale) && productNameEn != null && !productNameEn.isBlank()) {
            return productNameEn;
        }
        return productNameAr;
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public UUID getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getProductSlug() { return productSlug; }
    public String getProductNameAr() { return productNameAr; }
    public String getProductNameEn() { return productNameEn; }
    public String getPrimaryImageUrl() { return primaryImageUrl; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderItem that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}