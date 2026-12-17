package com.ecommerce.notification.domain.entity;

import com.ecommerce.sharedevents.AbstractInboxEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inbox_event", schema = "notification")
public class NotificationInboxEvent extends AbstractInboxEvent {

    protected NotificationInboxEvent() {
        super();
    }

    private NotificationInboxEvent(UUID eventId, String eventType, Instant processedAt) {
        super(eventId, eventType, processedAt);
    }

    public static NotificationInboxEvent record(UUID eventId, String eventType, Instant processedAt) {
        return new NotificationInboxEvent(eventId, eventType, processedAt);
    }
}