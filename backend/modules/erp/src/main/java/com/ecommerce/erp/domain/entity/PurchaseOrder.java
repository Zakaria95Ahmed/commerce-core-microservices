package com.ecommerce.erp.domain.entity;

import com.ecommerce.erp.domain.model.PurchaseOrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "purchase_order", schema = "erp")
public class PurchaseOrder {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "po_number", nullable = false, unique = true, length = 40)
    private String poNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PurchaseOrderStatus status;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "total_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCost;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;

    @Column(name = "ordered_at")
    private Instant orderedAt;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<PurchaseOrderItem> items = new LinkedHashSet<>();

    protected PurchaseOrder() {
        // Required by JPA
    }

    private PurchaseOrder(
            UUID id,
            String poNumber,
            Supplier supplier,
            String currencyCode,
            String notes,
            String createdBy,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.poNumber = Objects.requireNonNull(poNumber, "poNumber is required");
        this.supplier = Objects.requireNonNull(supplier, "supplier is required");
        this.status = PurchaseOrderStatus.DRAFT;
        this.currencyCode = (currencyCode == null || currencyCode.isBlank()) ? "EGP" : currencyCode.trim().toUpperCase(Locale.ROOT);
        this.totalCost = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        this.notes = (notes == null || notes.isBlank()) ? null : notes.trim();
        this.createdBy = (createdBy == null || createdBy.isBlank()) ? "admin" : createdBy.trim();
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static PurchaseOrder createDraft(
            String poNumber,
            Supplier supplier,
            String currencyCode,
            String notes,
            String createdBy,
            Instant now
    ) {
        return new PurchaseOrder(UUID.randomUUID(), poNumber, supplier, currencyCode, notes, createdBy, now);
    }

    public void addItem(UUID productId, String sku, String productName, int quantity, BigDecimal unitCost) {
        if (quantity <= 0 || unitCost == null || unitCost.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity and unit cost must be positive");
        }
        BigDecimal scaledUnit = unitCost.setScale(4, RoundingMode.HALF_UP);
        BigDecimal lineTotal = scaledUnit.multiply(BigDecimal.valueOf(quantity)).setScale(4, RoundingMode.HALF_UP);
        this.items.add(PurchaseOrderItem.create(this, productId, sku, productName, quantity, scaledUnit, lineTotal));
        this.totalCost = this.totalCost.add(lineTotal).setScale(4, RoundingMode.HALF_UP);
    }

    public void transitionTo(PurchaseOrderStatus nextStatus, Instant now) {
        if (!this.status.canTransitionTo(nextStatus)) {
            throw new IllegalStateException("Invalid PO transition from " + this.status + " to " + nextStatus);
        }
        this.status = nextStatus;
        if (nextStatus == PurchaseOrderStatus.ORDERED) {
            this.orderedAt = now;
        } else if (nextStatus == PurchaseOrderStatus.RECEIVED) {
            this.receivedAt = now;
        }
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public UUID getId() { return id; }
    public String getPoNumber() { return poNumber; }
    public Supplier getSupplier() { return supplier; }
    public PurchaseOrderStatus getStatus() { return status; }
    public String getCurrencyCode() { return currencyCode; }
    public BigDecimal getTotalCost() { return totalCost; }
    public String getNotes() { return notes; }
    public String getCreatedBy() { return createdBy; }
    public Instant getOrderedAt() { return orderedAt; }
    public Instant getReceivedAt() { return receivedAt; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Set<PurchaseOrderItem> getItems() { return Collections.unmodifiableSet(items); }
}