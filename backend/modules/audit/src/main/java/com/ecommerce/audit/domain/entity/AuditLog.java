package com.ecommerce.audit.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "audit_log", schema = "audit")
public class AuditLog {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "actor_user_id")
    private UUID actorUserId;

    @Column(name = "actor_username", nullable = false, length = 120)
    private String actorUsername;

    @Column(name = "action", nullable = false, length = 160)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 80)
    private String entityType;

    @Column(name = "entity_id", length = 120)
    private String entityId;

    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AuditLog() {
        // Required by JPA
    }

    private AuditLog(
            UUID id,
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String summary,
            String ipAddress,
            Instant occurredAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.actorUserId = actorUserId;
        this.actorUsername = truncate(requireNonBlank(actorUsername, "actorUsername"), 120);
        this.action = truncate(requireNonBlank(action, "action"), 160);
        this.entityType = truncate(requireNonBlank(entityType, "entityType"), 80);
        this.entityId = truncate(entityId, 120);
        this.summary = truncate(requireNonBlank(summary, "summary"), 500);
        this.ipAddress = truncate(ipAddress, 64);
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt is required");
    }

    public static AuditLog create(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String summary,
            String ipAddress,
            Instant occurredAt
    ) {
        return new AuditLog(UUID.randomUUID(), actorUserId, actorUsername, action, entityType, entityId, summary, ipAddress, occurredAt);
    }

    public UUID getId() { return id; }
    public UUID getActorUserId() { return actorUserId; }
    public String getActorUsername() { return actorUsername; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getSummary() { return summary; }
    public String getIpAddress() { return ipAddress; }
    public Instant getOccurredAt() { return occurredAt; }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}