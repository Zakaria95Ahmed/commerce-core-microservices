package com.ecommerce.sharedevents;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Reusable Idempotent Inbox / Processed Event base class.
 * Each consuming module stores processed event IDs in its own schema to prevent duplicate handling.
 */
@MappedSuperclass
public abstract class AbstractInboxEvent {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "event_type", nullable = false, length = 160)
    private String eventType;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private Instant processedAt;

    protected AbstractInboxEvent() {
        // Required by JPA
    }

    protected AbstractInboxEvent(UUID eventId, String eventType, Instant processedAt) {
        this.eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must not be blank");
        }
        this.eventType = eventType;
        this.processedAt = Objects.requireNonNull(processedAt, "processedAt must not be null");
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}