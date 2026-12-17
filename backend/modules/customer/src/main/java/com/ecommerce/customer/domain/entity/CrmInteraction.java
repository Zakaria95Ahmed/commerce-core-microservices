package com.ecommerce.customer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "crm_interaction", schema = "customer")
public class CrmInteraction {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "customer_email", nullable = false, length = 180)
    private String customerEmail;

    @Column(name = "channel", nullable = false, length = 30)
    private String channel;

    @Column(name = "summary", nullable = false, length = 200)
    private String summary;

    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "created_by", nullable = false, length = 80)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CrmInteraction() {
        // Required by JPA
    }

    private CrmInteraction(
            UUID id,
            String customerEmail,
            String channel,
            String summary,
            String details,
            String createdBy,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        if (customerEmail == null || customerEmail.isBlank()) {
            throw new IllegalArgumentException("customerEmail must not be blank");
        }
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("summary must not be blank");
        }
        this.customerEmail = customerEmail.trim().toLowerCase(Locale.ROOT);
        this.channel = normalizeChannel(channel);
        this.summary = summary.trim();
        this.details = (details == null || details.isBlank()) ? null : details.trim();
        this.createdBy = (createdBy == null || createdBy.isBlank()) ? "admin" : createdBy.trim();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
    }

    public static CrmInteraction create(
            String customerEmail,
            String channel,
            String summary,
            String details,
            String createdBy,
            Instant now
    ) {
        return new CrmInteraction(UUID.randomUUID(), customerEmail, channel, summary, details, createdBy, now);
    }

    private static String normalizeChannel(String channel) {
        if (channel == null || channel.isBlank()) {
            return "NOTE";
        }
        String upper = channel.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "NOTE", "CALL", "WHATSAPP", "EMAIL", "MEETING", "RETENTION" -> upper;
            default -> "NOTE";
        };
    }

    public UUID getId() { return id; }
    public String getCustomerEmail() { return customerEmail; }
    public String getChannel() { return channel; }
    public String getSummary() { return summary; }
    public String getDetails() { return details; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}