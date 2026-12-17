package com.ecommerce.ordering.api.event;

import com.ecommerce.sharedevents.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderPlacedEvent(
        UUID eventId,
        UUID orderId,
        String orderNumber,
        UUID trackingCode,
        String customerEmail,
        BigDecimal totalAmount,
        String currencyCode,
        Instant occurredAt
) implements DomainEvent {

    public static final String EVENT_TYPE = "OrderPlaced";

    @Override
    public String eventType() {
        return EVENT_TYPE;
    }

    @Override
    public String aggregateId() {
        return orderId.toString();
    }
}