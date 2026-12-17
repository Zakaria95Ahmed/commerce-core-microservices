package com.ecommerce.catalog.api.event;

import com.ecommerce.sharedevents.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProductChangedEvent(
        UUID eventId,
        UUID productId,
        String sku,
        String changeType,
        Instant occurredAt
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ProductChanged";
    }

    @Override
    public String aggregateId() {
        return productId.toString();
    }
}