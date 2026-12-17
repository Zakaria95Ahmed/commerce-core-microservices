package com.ecommerce.erp.domain.entity;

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
@Table(name = "purchase_order_item", schema = "erp")
public class PurchaseOrderItem {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "sku", nullable = false, length = 80)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal;

    protected PurchaseOrderItem() {
        // Required by JPA
    }

    private PurchaseOrderItem(
            UUID id,
            PurchaseOrder purchaseOrder,
            UUID productId,
            String sku,
            String productName,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineTotal
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.purchaseOrder = Objects.requireNonNull(purchaseOrder, "purchaseOrder is required");
        this.productId = Objects.requireNonNull(productId, "productId is required");
        this.sku = Objects.requireNonNull(sku, "sku is required").trim();
        this.productName = Objects.requireNonNull(productName, "productName is required").trim();
        this.quantity = quantity;
        this.unitCost = Objects.requireNonNull(unitCost, "unitCost is required");
        this.lineTotal = Objects.requireNonNull(lineTotal, "lineTotal is required");
    }

    static PurchaseOrderItem create(
            PurchaseOrder purchaseOrder,
            UUID productId,
            String sku,
            String productName,
            int quantity,
            BigDecimal unitCost,
            BigDecimal lineTotal
    ) {
        return new PurchaseOrderItem(UUID.randomUUID(), purchaseOrder, productId, sku, productName, quantity, unitCost, lineTotal);
    }

    public UUID getId() { return id; }
    public PurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public UUID getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitCost() { return unitCost; }
    public BigDecimal getLineTotal() { return lineTotal; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PurchaseOrderItem that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}