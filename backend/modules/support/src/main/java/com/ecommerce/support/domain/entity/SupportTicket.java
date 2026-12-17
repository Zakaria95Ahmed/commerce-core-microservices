package com.ecommerce.support.domain.entity;

import com.ecommerce.support.domain.model.TicketPriority;
import com.ecommerce.support.domain.model.TicketStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "support_ticket", schema = "support")
public class SupportTicket {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "ticket_number", nullable = false, unique = true, length = 40)
    private String ticketNumber;

    @Column(name = "tracking_code", nullable = false, unique = true, updatable = false)
    private UUID trackingCode;

    @Column(name = "customer_name", nullable = false, length = 160)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 180)
    private String customerEmail;

    @Column(name = "customer_phone", length = 40)
    private String customerPhone;

    @Column(name = "order_number", length = 40)
    private String orderNumber;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private TicketPriority priority;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<TicketReply> replies = new LinkedHashSet<>();

    protected SupportTicket() {
        // Required by JPA
    }

    private SupportTicket(
            UUID id,
            String ticketNumber,
            UUID trackingCode,
            String customerName,
            String customerEmail,
            String customerPhone,
            String orderNumber,
            String subject,
            String message,
            TicketPriority priority,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.ticketNumber = requireNonBlank(ticketNumber, "ticketNumber");
        this.trackingCode = Objects.requireNonNull(trackingCode, "trackingCode is required");
        this.customerName = requireNonBlank(customerName, "customerName");
        this.customerEmail = requireNonBlank(customerEmail, "customerEmail");
        this.customerPhone = trimOrNull(customerPhone);
        this.orderNumber = trimOrNull(orderNumber);
        this.subject = requireNonBlank(subject, "subject");
        this.message = requireNonBlank(message, "message");
        this.status = TicketStatus.OPEN;
        this.priority = priority == null ? TicketPriority.NORMAL : priority;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static SupportTicket open(
            String ticketNumber,
            String customerName,
            String customerEmail,
            String customerPhone,
            String orderNumber,
            String subject,
            String message,
            TicketPriority priority,
            Instant now
    ) {
        return new SupportTicket(
                UUID.randomUUID(),
                ticketNumber,
                UUID.randomUUID(),
                customerName,
                customerEmail,
                customerPhone,
                orderNumber,
                subject,
                message,
                priority,
                now
        );
    }

    public void addReply(String authorName, String authorType, String replyMessage, Instant now) {
        this.replies.add(TicketReply.create(this, authorName, authorType, replyMessage, now));
        if ("STAFF".equalsIgnoreCase(authorType) && this.status == TicketStatus.OPEN) {
            this.status = TicketStatus.IN_PROGRESS;
        }
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void changeStatus(TicketStatus nextStatus, Instant now) {
        this.status = Objects.requireNonNull(nextStatus, "status is required");
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public UUID getId() { return id; }
    public String getTicketNumber() { return ticketNumber; }
    public UUID getTrackingCode() { return trackingCode; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public String getOrderNumber() { return orderNumber; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public TicketStatus getStatus() { return status; }
    public TicketPriority getPriority() { return priority; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Set<TicketReply> getReplies() { return Collections.unmodifiableSet(replies); }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}