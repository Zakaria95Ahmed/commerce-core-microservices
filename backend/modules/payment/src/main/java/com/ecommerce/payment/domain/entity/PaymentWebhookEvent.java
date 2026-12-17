package com.ecommerce.payment.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "payment_webhook_event", schema = "payment")
public class PaymentWebhookEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "provider_code", nullable = false, length = 30)
    private String providerCode;

    @Column(name = "external_event_id", nullable = false, length = 160)
    private String externalEventId;

    @Column(name = "provider_reference", length = 120)
    private String providerReference;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    @Column(name = "processing_status", nullable = false, length = 30)
    private String processingStatus;

    @Column(name = "payload_sanitized", nullable = false, columnDefinition = "TEXT")
    private String payloadSanitized;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    protected PaymentWebhookEvent() {
        // Required by JPA
    }

    private PaymentWebhookEvent(
            UUID id,
            String providerCode,
            String externalEventId,
            String providerReference,
            String eventType,
            String processingStatus,
            String payloadSanitized,
            Instant receivedAt
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.providerCode = Objects.requireNonNull(providerCode, "providerCode is required").trim().toUpperCase(Locale.ROOT);
        this.externalEventId = Objects.requireNonNull(externalEventId, "externalEventId is required").trim();
        this.providerReference = providerReference;
        this.eventType = Objects.requireNonNull(eventType, "eventType is required").trim();
        this.processingStatus = Objects.requireNonNull(processingStatus, "processingStatus is required").trim();
        this.payloadSanitized = Objects.requireNonNull(payloadSanitized, "payloadSanitized is required");
        this.receivedAt = Objects.requireNonNull(receivedAt, "receivedAt is required");
    }

    public static PaymentWebhookEvent receive(
            String providerCode,
            String externalEventId,
            String providerReference,
            String eventType,
            String payloadSanitized,
            Instant now
    ) {
        return new PaymentWebhookEvent(
                UUID.randomUUID(), providerCode, externalEventId, providerReference, eventType, "RECEIVED", payloadSanitized, now
        );
    }

    public void markProcessed(String status, Instant now) {
        this.processingStatus = status;
        this.processedAt = Objects.requireNonNull(now, "processedAt is required");
    }

    public UUID getId() { return id; }
    public String getProviderCode() { return providerCode; }
    public String getExternalEventId() { return externalEventId; }
    public String getProviderReference() { return providerReference; }
    public String getEventType() { return eventType; }
    public String getProcessingStatus() { return processingStatus; }
    public String getPayloadSanitized() { return payloadSanitized; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getProcessedAt() { return processedAt; }
}