package com.ecommerce.notificationservice.messaging;

import com.ecommerce.notification.api.NotificationDispatcher;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationKafkaConsumersTest {

    @Test
    void consumesOrderPlacedEnvelopeAndDispatchesIdempotently() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        UUID eventId = UUID.randomUUID();
        when(dispatcher.dispatchIdempotent(
                eq(eventId), eq("OrderPlaced"), eq("EMAIL"), eq("buyer@store.eg"),
                contains("ORD-2026-100"), contains("1999.00"), eq("ORDER_PLACED"), eq("ORD-2026-100")
        )).thenReturn(true);

        NotificationKafkaConsumers consumer = new NotificationKafkaConsumers(dispatcher);
        String payload = "{\\\"orderNumber\\\":\\\"ORD-2026-100\\\",\\\"customerEmail\\\":\\\"buyer@store.eg\\\",\\\"trackingCode\\\":\\\"TRK-99\\\",\\\"totalAmount\\\":\\\"1999.00\\\",\\\"currencyCode\\\":\\\"EGP\\\"}";
        String envelope = "{\"eventId\":\"" + eventId + "\",\"eventType\":\"OrderPlaced\",\"payloadJson\":\"" + payload + "\"}";

        consumer.onOrderingEvent(envelope);

        verify(dispatcher).dispatchIdempotent(
                eq(eventId), eq("OrderPlaced"), eq("EMAIL"), eq("buyer@store.eg"),
                contains("ORD-2026-100"), contains("1999.00"), eq("ORDER_PLACED"), eq("ORD-2026-100")
        );
    }

    @Test
    void consumesNotificationCommandEnvelopeAndDispatchesIdempotently() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        UUID eventId = UUID.randomUUID();
        NotificationKafkaConsumers consumer = new NotificationKafkaConsumers(dispatcher);

        String cmd = "{\"eventId\":\"" + eventId + "\",\"eventType\":\"EXPORT_READY\",\"channel\":\"IN_APP\",\"recipient\":\"superadmin\",\"subject\":\"Export Ready\",\"body\":\"File ready\",\"templateCode\":\"EXPORT_READY\",\"referenceId\":\"job-1\"}";
        consumer.onNotificationCommand(cmd);

        verify(dispatcher).dispatchIdempotent(
                eventId, "EXPORT_READY", "IN_APP", "superadmin", "Export Ready", "File ready", "EXPORT_READY", "job-1"
        );
    }

    @Test
    void rejectsMalformedJsonSoKafkaErrorHandlerRoutesToDeadLetterTopic() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        NotificationKafkaConsumers consumer = new NotificationKafkaConsumers(dispatcher);

        assertThatThrownBy(() -> consumer.onOrderingEvent("{not-valid-json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Malformed JSON");
    }
}