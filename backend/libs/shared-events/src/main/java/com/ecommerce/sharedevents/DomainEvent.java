package com.ecommerce.sharedevents;

import java.time.Instant;
import java.util.UUID;

/**
 * Public contract implemented by all immutable domain event records under module api.event packages.
 */
public interface DomainEvent {

    UUID eventId();

    String eventType();

    String aggregateId();

    Instant occurredAt();
}