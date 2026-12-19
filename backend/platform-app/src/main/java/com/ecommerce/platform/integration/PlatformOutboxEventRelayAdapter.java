package com.ecommerce.platform.integration;

import com.ecommerce.notification.api.NotificationDispatcher;
import com.ecommerce.ordering.api.OrderingEventPublisherPort;
import com.ecommerce.ordering.api.event.OrderPlacedEvent;
import com.ecommerce.ordering.api.event.OrderStatusChangedEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.microservices.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class PlatformOutboxEventRelayAdapter implements OrderingEventPublisherPort {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final NotificationDispatcher notificationDispatcher;

    public PlatformOutboxEventRelayAdapter(NotificationDispatcher notificationDispatcher) {
        this.notificationDispatcher = notificationDispatcher;
    }

    @Override
    public void publish(UUID eventId, String eventType, String payloadJson) {
        JsonNode payload = parsePayload(payloadJson);
        if (OrderPlacedEvent.EVENT_TYPE.equals(eventType)) {
            String orderNumber = payload.path("orderNumber").asText("");
            String customerEmail = payload.path("customerEmail").asText("");
            String trackingCode = payload.path("trackingCode").asText("");
            String totalAmount = payload.path("totalAmount").asText("0");
            String currencyCode = payload.path("currencyCode").asText("EGP");

            notificationDispatcher.dispatchIdempotent(
                    eventId,
                    eventType,
                    "EMAIL",
                    customerEmail,
                    "تأكيد الطلب " + orderNumber,
                    "تم استلام طلبك بنجاح بإجمالي " + totalAmount + " " + currencyCode + " — رمز التتبع: " + trackingCode,
                    "ORDER_PLACED",
                    orderNumber
            );
        } else if (OrderStatusChangedEvent.EVENT_TYPE.equals(eventType)) {
            String orderNumber = payload.path("orderNumber").asText("");
            String customerEmail = payload.path("customerEmail").asText("");
            String newStatus = payload.path("newStatus").asText("");

            notificationDispatcher.dispatchIdempotent(
                    eventId,
                    eventType,
                    "EMAIL",
                    customerEmail,
                    "تحديث حالة الطلب " + orderNumber,
                    "تم تحديث حالة طلبك رقم " + orderNumber + " إلى: " + newStatus,
                    "ORDER_STATUS_CHANGED",
                    orderNumber
            );
        }
    }

    private static JsonNode parsePayload(String payloadJson) {
        try {
            return JSON.readTree(payloadJson);
        } catch (IOException e) {
            throw new IllegalArgumentException("Malformed outbox JSON payload", e);
        }
    }
}