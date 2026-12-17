package com.ecommerce.sharedevents;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Reusable Transactional Outbox base class.
 * Each producing module maps its own @Entity inside its dedicated PostgreSQL schema
 * so events persist atomically in the producer's local transaction without cross-schema coupling.
 */
@MappedSuperclass
public abstract class AbstractOutboxEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "aggregate_type", nullable = false, length = 120)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, length = 120)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 160)
    private String eventType;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutboxStatus status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    protected AbstractOutboxEvent() {
        // Required by JPA
    }

    protected AbstractOutboxEvent(
            UUID id,
            String aggregateType,
            String aggregateId,
            String eventType,
            String payload,
            Instant occurredAt
    ) {
        this.id = Objects.requireNonNull(id, "Outbox event id must not be null");
        this.aggregateType = requireNonBlank(aggregateType, "aggregateType");
        this.aggregateId = requireNonBlank(aggregateId, "aggregateId");
        this.eventType = requireNonBlank(eventType, "eventType");
        this.payload = requireNonBlank(payload, "payload");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        this.status = OutboxStatus.PENDING;
        this.retryCount = 0;
    }

    public void markPublished(Instant timestamp) {
        if (this.status == OutboxStatus.PUBLISHED) {
            return;
        }
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Objects.requireNonNull(timestamp, "publishedAt timestamp must not be null");
        this.lastError = null;
    }

    public void recordFailure(String errorMessage, int maxRetries) {
        if (this.status == OutboxStatus.PUBLISHED) {
            throw new IllegalStateException("Cannot mark an already published outbox event as failed: " + this.id);
        }
        this.retryCount++;
        this.lastError = errorMessage != null && errorMessage.length() > 1000
                ? errorMessage.substring(0, 1000)
                : errorMessage;
        if (this.retryCount >= maxRetries) {
            this.status = OutboxStatus.FAILED;
        }
    }

    public UUID getId() {
        return id;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public String getLastError() {
        return lastError;
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}