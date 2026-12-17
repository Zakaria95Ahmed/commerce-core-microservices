package com.ecommerce.ordering.domain.entity;

import com.ecommerce.sharedevents.AbstractOutboxEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_event", schema = "ordering")
public class OrderingOutboxEvent extends AbstractOutboxEvent {

    protected OrderingOutboxEvent() {
        super();
    }

    private OrderingOutboxEvent(
            UUID id,
            String aggregateType,
            String aggregateId,
            String eventType,
            String payload,
            Instant occurredAt
    ) {
        super(id, aggregateType, aggregateId, eventType, payload, occurredAt);
    }

    public static OrderingOutboxEvent pending(
            UUID eventId,
            String aggregateId,
            String eventType,
            String payload,
            Instant occurredAt
    ) {
        return new OrderingOutboxEvent(eventId, "CustomerOrder", aggregateId, eventType, payload, occurredAt);
    }
}