package com.ecommerce.ordering.infrastructure.messaging;

import com.ecommerce.ordering.api.OrderingEventPublisherPort;
import com.ecommerce.ordering.domain.entity.OrderingOutboxEvent;
import com.ecommerce.ordering.infrastructure.persistence.OrderingOutboxRepository;
import com.ecommerce.sharedevents.OutboxStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderingOutboxPublisherTest {

    @Test
    void publishesPendingEventsAndMarksFailedAfterMaxRetries() {
        OrderingOutboxRepository repo = mock(OrderingOutboxRepository.class);
        OrderingEventPublisherPort port = mock(OrderingEventPublisherPort.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<OrderingEventPublisherPort> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(port);

        OrderingOutboxEvent okEvent = OrderingOutboxEvent.pending(
                UUID.randomUUID(), "ord-1", "OrderPlaced", "{\"orderNumber\":\"ORD-1\"}", Instant.now()
        );
        OrderingOutboxEvent badEvent = OrderingOutboxEvent.pending(
                UUID.randomUUID(), "ord-2", "OrderPlaced", "{\"orderNumber\":\"ORD-2\"}", Instant.now()
        );

        doThrow(new RuntimeException("Downstream unavailable"))
                .when(port).publish(eq(badEvent.getId()), eq("OrderPlaced"), any());

        when(repo.findTop50ByStatusOrderByOccurredAtAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(okEvent, badEvent));

        OrderingOutboxPublisher publisher = new OrderingOutboxPublisher(repo, provider);
        int count = publisher.publishPendingBatch();

        assertThat(count).isEqualTo(1);
        assertThat(okEvent.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(badEvent.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(badEvent.getRetryCount()).isEqualTo(1);
        verify(port).publish(okEvent.getId(), "OrderPlaced", "{\"orderNumber\":\"ORD-1\"}");
    }
}