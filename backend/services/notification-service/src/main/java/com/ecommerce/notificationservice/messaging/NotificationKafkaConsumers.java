package com.ecommerce.notificationservice.messaging;

import com.ecommerce.notification.api.NotificationDispatcher;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Component
public class NotificationKafkaConsumers {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumers.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final NotificationDispatcher notificationDispatcher;

    public NotificationKafkaConsumers(NotificationDispatcher notificationDispatcher) {
        this.notificationDispatcher = notificationDispatcher;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.ordering-events:ecommerce.ordering.events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service-group}"
    )
    public void onOrderingEvent(String messageJson) {
        JsonNode envelope = readJson(messageJson, "ordering event envelope");
        UUID eventId = parseUuid(envelope.path("eventId").asText(""));
        String eventType = envelope.path("eventType").asText("");
        String payloadJson = envelope.path("payloadJson").asText("");
        if (eventType.isBlank() || payloadJson.isBlank()) {
            throw new IllegalArgumentException("Missing eventType or payloadJson in Kafka ordering event");
        }

        JsonNode payload = readJson(payloadJson, "ordering event payload");
        if ("OrderPlaced".equals(eventType)) {
            String orderNumber = payload.path("orderNumber").asText("");
            String customerEmail = payload.path("customerEmail").asText("customer@store.local");
            String trackingCode = payload.path("trackingCode").asText("");
            String totalAmount = payload.path("totalAmount").asText("0");
            String currencyCode = payload.path("currencyCode").asText("EGP");

            boolean processed = notificationDispatcher.dispatchIdempotent(
                    eventId,
                    eventType,
                    "EMAIL",
                    customerEmail,
                    "تأكيد الطلب " + orderNumber,
                    "تم استلام طلبك بنجاح بإجمالي " + totalAmount + " " + currencyCode + " — رمز التتبع: " + trackingCode,
                    "ORDER_PLACED",
                    orderNumber
            );
            log.info("[Kafka Consumer] OrderPlaced {} processed={} (eventId={})", orderNumber, processed, eventId);
        } else if ("OrderStatusChanged".equals(eventType)) {
            String orderNumber = payload.path("orderNumber").asText("");
            String customerEmail = payload.path("customerEmail").asText("customer@store.local");
            String newStatus = payload.path("newStatus").asText("");

            boolean processed = notificationDispatcher.dispatchIdempotent(
                    eventId,
                    eventType,
                    "EMAIL",
                    customerEmail,
                    "تحديث حالة الطلب " + orderNumber,
                    "تم تحديث حالة طلبك رقم " + orderNumber + " إلى: " + newStatus,
                    "ORDER_STATUS_CHANGED",
                    orderNumber
            );
            log.info("[Kafka Consumer] OrderStatusChanged {} -> {} processed={} (eventId={})",
                    orderNumber, newStatus, processed, eventId);
        } else {
            log.debug("[Kafka Consumer] Ignoring unhandled ordering eventType={}", eventType);
        }
    }

    @KafkaListener(
            topics = "${app.kafka.topics.notification-commands:ecommerce.notification.commands}",
            groupId = "${spring.kafka.consumer.group-id:notification-service-group}"
    )
    public void onNotificationCommand(String messageJson) {
        JsonNode cmd = readJson(messageJson, "notification command");
        UUID eventId = parseUuid(cmd.path("eventId").asText(""));
        String eventType = cmd.path("eventType").asText("NOTIFICATION_COMMAND");
        String channel = cmd.path("channel").asText("IN_APP");
        String recipient = cmd.path("recipient").asText("");
        String subject = cmd.path("subject").asText("");
        String body = cmd.path("body").asText("");
        String templateCode = cmd.path("templateCode").asText(null);
        String referenceId = cmd.path("referenceId").asText(null);

        if (recipient.isBlank() || subject.isBlank() || body.isBlank()) {
            throw new IllegalArgumentException("Notification command missing required recipient/subject/body");
        }

        boolean processed = notificationDispatcher.dispatchIdempotent(
                eventId, eventType, channel, recipient, subject, body, templateCode, referenceId
        );
        log.info("[Kafka Consumer] NotificationCommand template={} processed={} (eventId={})",
                templateCode, processed, eventId);
    }

    private static JsonNode readJson(String raw, String label) {
        try {
            return JSON.readTree(raw);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Malformed JSON in " + label, ex);
        }
    }

    private static UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Missing eventId UUID in Kafka message");
        }
        return UUID.fromString(raw.trim());
    }
}