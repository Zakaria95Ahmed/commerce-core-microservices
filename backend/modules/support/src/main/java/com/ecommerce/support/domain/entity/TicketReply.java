package com.ecommerce.support.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "ticket_reply", schema = "support")
public class TicketReply {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @Column(name = "author_name", nullable = false, length = 160)
    private String authorName;

    @Column(name = "author_type", nullable = false, length = 20)
    private String authorType;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TicketReply() {
        // Required by JPA
    }

    private TicketReply(UUID id, SupportTicket ticket, String authorName, String authorType, String message, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.ticket = Objects.requireNonNull(ticket, "ticket is required");
        this.authorName = Objects.requireNonNull(authorName, "authorName is required").trim();
        this.authorType = Objects.requireNonNull(authorType, "authorType is required").trim().toUpperCase();
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Reply message must not be blank");
        }
        this.message = message.trim();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    static TicketReply create(SupportTicket ticket, String authorName, String authorType, String message, Instant createdAt) {
        return new TicketReply(UUID.randomUUID(), ticket, authorName, authorType, message, createdAt);
    }

    public UUID getId() { return id; }
    public SupportTicket getTicket() { return ticket; }
    public String getAuthorName() { return authorName; }
    public String getAuthorType() { return authorType; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TicketReply that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}