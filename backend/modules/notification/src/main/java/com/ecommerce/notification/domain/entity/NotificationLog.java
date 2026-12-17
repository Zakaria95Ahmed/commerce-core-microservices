package com.ecommerce.notification.domain.entity;

import com.ecommerce.notification.domain.model.NotificationChannel;
import com.ecommerce.notification.domain.model.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification_log", schema = "notification")
public class NotificationLog {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(name = "recipient", nullable = false, length = 180)
    private String recipient;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private NotificationStatus status;

    @Column(name = "template_code", length = 80)
    private String templateCode;

    @Column(name = "reference_id", length = 120)
    private String referenceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected NotificationLog() {
        // Required by JPA
    }

    private NotificationLog(
            UUID id,
            NotificationChannel channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.channel = Objects.requireNonNull(channel, "channel is required");
        this.recipient = Objects.requireNonNull(recipient, "recipient is required").trim();
        this.subject = Objects.requireNonNull(subject, "subject is required").trim();
        this.body = Objects.requireNonNull(body, "body is required").trim();
        this.status = NotificationStatus.SENT;
        this.templateCode = templateCode;
        this.referenceId = referenceId;
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.sentAt = now;
    }

    public static NotificationLog recordSent(
            NotificationChannel channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId,
            Instant now
    ) {
        return new NotificationLog(UUID.randomUUID(), channel, recipient, subject, body, templateCode, referenceId, now);
    }

    public UUID getId() { return id; }
    public NotificationChannel getChannel() { return channel; }
    public String getRecipient() { return recipient; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public NotificationStatus getStatus() { return status; }
    public String getTemplateCode() { return templateCode; }
    public String getReferenceId() { return referenceId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}