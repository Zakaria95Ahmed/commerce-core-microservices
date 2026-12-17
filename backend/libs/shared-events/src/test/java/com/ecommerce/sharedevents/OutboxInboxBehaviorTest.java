package com.ecommerce.sharedevents;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboxInboxBehaviorTest {

    private static final class TestOutboxEvent extends AbstractOutboxEvent {
        TestOutboxEvent(UUID id, String aggType, String aggId, String eventType, String payload, Instant occurredAt) {
            super(id, aggType, aggId, eventType, payload, occurredAt);
        }
    }

    private static final class TestInboxEvent extends AbstractInboxEvent {
        TestInboxEvent(UUID eventId, String eventType, Instant processedAt) {
            super(eventId, eventType, processedAt);
        }
    }

    @Test
    void shouldTransitionOutboxFromPendingToFailedAfterMaxRetries() {
        Instant now = Instant.now();
        TestOutboxEvent event = new TestOutboxEvent(
                UUID.randomUUID(), "Order", "ORD-1001", "OrderPlaced", "{\"orderId\":\"ORD-1001\"}", now
        );

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);

        event.recordFailure("Transient broker timeout", 3);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getRetryCount()).isEqualTo(1);

        event.recordFailure("Retry 2 failed", 3);
        event.recordFailure("Retry 3 failed", 3);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getRetryCount()).isEqualTo(3);
    }

    @Test
    void shouldMarkPublishedAndRejectFailureAfterPublish() {
        Instant now = Instant.now();
        TestOutboxEvent event = new TestOutboxEvent(
                UUID.randomUUID(), "Product", "PRD-10", "ProductChanged", "{}", now
        );

        event.markPublished(now.plusSeconds(2));
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event.getPublishedAt()).isEqualTo(now.plusSeconds(2));

        assertThatThrownBy(() -> event.recordFailure("Late error", 3))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldRecordProcessedEventIdInInbox() {
        UUID eventId = UUID.randomUUID();
        Instant processedAt = Instant.now();
        TestInboxEvent inbox = new TestInboxEvent(eventId, "OrderPlaced", processedAt);

        assertThat(inbox.getEventId()).isEqualTo(eventId);
        assertThat(inbox.getEventType()).isEqualTo("OrderPlaced");
        assertThat(inbox.getProcessedAt()).isEqualTo(processedAt);
    }
}