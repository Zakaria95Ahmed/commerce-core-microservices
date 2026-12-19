package com.ecommerce.platform.integration;

import com.ecommerce.notification.api.NotificationDispatcher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Primary NotificationDispatcher in Microservices mode: forwards direct in-app/email notification
 * commands asynchronously over Apache Kafka to the standalone notification-service (port 8082).
 */
@Component
@Primary
@ConditionalOnProperty(name = "app.microservices.kafka.enabled", havingValue = "true")
public class KafkaNotificationDispatcherAdapter implements NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationDispatcherAdapter.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String notificationCommandsTopic;

    public KafkaNotificationDispatcherAdapter(
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.microservices.kafka.topics.notification-commands:ecommerce.notification.commands}") String notificationCommandsTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.notificationCommandsTopic = notificationCommandsTopic;
    }

    @Override
    public void dispatch(String channel, String recipient, String subject, String body, String templateCode, String referenceId) {
        dispatchIdempotent(UUID.randomUUID(), templateCode != null ? templateCode : "NOTIFICATION_COMMAND",
                channel, recipient, subject, body, templateCode, referenceId);
    }

    @Override
    public boolean dispatchIdempotent(
            UUID eventId,
            String eventType,
            String channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId
    ) {
        try {
            UUID safeEventId = eventId != null ? eventId : UUID.randomUUID();
            String key = (referenceId != null && !referenceId.isBlank()) ? referenceId : safeEventId.toString();
            NotificationCommandEnvelope command = new NotificationCommandEnvelope(
                    safeEventId.toString(),
                    eventType != null ? eventType : "NOTIFICATION_COMMAND",
                    channel,
                    recipient,
                    subject,
                    body,
                    templateCode,
                    referenceId,
                    Instant.now().toString()
            );
            String payload = JSON.writeValueAsString(command);
            kafkaTemplate.send(notificationCommandsTopic, key, payload).get(10, TimeUnit.SECONDS);
            log.info("[Kafka Command] Dispatched {} (eventId={}, channel={}) -> {}",
                    templateCode, safeEventId, channel, notificationCommandsTopic);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted sending Kafka notification command: {}", ex.getMessage());
            return false;
        } catch (Exception ex) {
            log.warn("Failed to dispatch Kafka notification command (template={}): {}", templateCode, ex.getMessage());
            return false;
        }
    }

    public record NotificationCommandEnvelope(
            String eventId,
            String eventType,
            String channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId,
            String occurredAt
    ) {
    }
}