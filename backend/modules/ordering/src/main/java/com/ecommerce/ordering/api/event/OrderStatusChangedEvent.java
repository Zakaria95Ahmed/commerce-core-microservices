package com.ecommerce.ordering.api.event;

import com.ecommerce.sharedevents.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record OrderStatusChangedEvent(
        UUID eventId,
        UUID orderId,
        String orderNumber,
        String customerEmail,
        String newStatus,
        Instant occurredAt
) implements DomainEvent {

    public static final String EVENT_TYPE = "OrderStatusChanged";

    @Override
    public String eventType() {
        return EVENT_TYPE;
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}