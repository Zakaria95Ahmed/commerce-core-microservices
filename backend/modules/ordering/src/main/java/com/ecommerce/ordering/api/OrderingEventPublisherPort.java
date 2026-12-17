package com.ecommerce.ordering.api;

import java.util.UUID;

/**
 * Outbound port implemented by platform-app (in monolith) or Kafka adapter (when extracted)
 * to deliver persisted Outbox events to downstream module consumers.
 */
public interface OrderingEventPublisherPort {

    void publish(UUID eventId, String eventType, String payloadJson);
}