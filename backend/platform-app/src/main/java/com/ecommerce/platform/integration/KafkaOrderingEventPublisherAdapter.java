package com.ecommerce.platform.integration;

import com.ecommerce.ordering.api.OrderingEventPublisherPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Strangler-Fig Outbox Producer: relays persisted ordering.outbox_event rows to Apache Kafka
 * with synchronous broker acknowledgement so outbox rows remain PENDING if Kafka is unreachable.
 */
@Component
@ConditionalOnProperty(name = "app.microservices.kafka.enabled", havingValue = "true")
public class KafkaOrderingEventPublisherAdapter implements OrderingEventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaOrderingEventPublisherAdapter.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String orderingEventsTopic;

    public KafkaOrderingEventPublisherAdapter(
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.microservices.kafka.topics.ordering-events:ecommerce.ordering.events}") String orderingEventsTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.orderingEventsTopic = orderingEventsTopic;
    }

    @Override
    public void publish(UUID eventId, String eventType, String payloadJson) {
        try {
            String partitionKey = extractPartitionKey(payloadJson, eventId);
            OrderingEventEnvelope envelope = new OrderingEventEnvelope(
                    eventId.toString(),
                    eventType,
                    payloadJson,
                    Instant.now().toString()
            );
            String message = JSON.writeValueAsString(envelope);

            kafkaTemplate.send(orderingEventsTopic, partitionKey, message).get(10, TimeUnit.SECONDS);
            log.info("[Kafka Outbox] Published {} (eventId={}, key={}) -> {}", eventType, eventId, partitionKey, orderingEventsTopic);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing outbox event " + eventId + " to Kafka", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to publish outbox event " + eventId + " to Kafka: " + ex.getMessage(), ex);
        }
    }

    private static String extractPartitionKey(String payloadJson, UUID fallbackEventId) {
        try {
            JsonNode node = JSON.readTree(payloadJson);
            String orderNumber = node.path("orderNumber").asText("");
            if (!orderNumber.isBlank()) {
                return orderNumber;
            }
            String orderId = node.path("orderId").asText("");
            if (!orderId.isBlank()) {
                return orderId;
            }
        } catch (Exception ignored) {
        }
        return fallbackEventId.toString();
    }

    public record OrderingEventEnvelope(
            String eventId,
            String eventType,
            String payloadJson,
            String publishedAt
    ) {
    }
}