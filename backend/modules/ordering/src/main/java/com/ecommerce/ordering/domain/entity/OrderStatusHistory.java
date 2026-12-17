package com.ecommerce.ordering.domain.entity;

import com.ecommerce.ordering.domain.model.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "order_status_history", schema = "ordering")
public class OrderStatusHistory {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    private OrderStatus toStatus;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "changed_by", length = 120)
    private String changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected OrderStatusHistory() {
        // Required by JPA
    }

    private OrderStatusHistory(
            UUID id,
            CustomerOrder order,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            String note,
            String changedBy,
            Instant changedAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.order = Objects.requireNonNull(order, "order is required");
        this.fromStatus = fromStatus;
        this.toStatus = Objects.requireNonNull(toStatus, "toStatus is required");
        this.note = note;
        this.changedBy = changedBy;
        this.changedAt = Objects.requireNonNull(changedAt, "changedAt is required");
    }

    static OrderStatusHistory record(
            CustomerOrder order,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            String note,
            String changedBy,
            Instant changedAt
    ) {
        return new OrderStatusHistory(UUID.randomUUID(), order, fromStatus, toStatus, note, changedBy, changedAt);
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public OrderStatus getFromStatus() { return fromStatus; }
    public OrderStatus getToStatus() { return toStatus; }
    public String getNote() { return note; }
    public String getChangedBy() { return changedBy; }
    public Instant getChangedAt() { return changedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderStatusHistory that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}