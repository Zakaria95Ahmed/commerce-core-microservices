package com.ecommerce.ordering.infrastructure.messaging;

import com.ecommerce.ordering.api.OrderingEventPublisherPort;
import com.ecommerce.ordering.domain.entity.OrderingOutboxEvent;
import com.ecommerce.ordering.infrastructure.persistence.OrderingOutboxRepository;
import com.ecommerce.sharedevents.OutboxStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class OrderingOutboxPublisher {

    public static final int MAX_RETRIES = 5;
    private static final Logger log = LoggerFactory.getLogger(OrderingOutboxPublisher.class);

    private final OrderingOutboxRepository outboxRepository;
    private final ObjectProvider<OrderingEventPublisherPort> publisherPortProvider;

    public OrderingOutboxPublisher(
            OrderingOutboxRepository outboxRepository,
            ObjectProvider<OrderingEventPublisherPort> publisherPortProvider
    ) {
        this.outboxRepository = outboxRepository;
        this.publisherPortProvider = publisherPortProvider;
    }

    @Scheduled(fixedDelayString = "${app.events.outbox.poll-ms:2000}")
    @Transactional
    public int publishPendingBatch() {
        OrderingEventPublisherPort publisher = publisherPortProvider.getIfAvailable();
        if (publisher == null) {
            return 0;
        }
        List<OrderingOutboxEvent> pending = outboxRepository.findTop50ByStatusOrderByOccurredAtAsc(OutboxStatus.PENDING);
        int publishedCount = 0;
        for (OrderingOutboxEvent event : pending) {
            try {
                publisher.publish(event.getId(), event.getEventType(), event.getPayload());
                event.markPublished(Instant.now());
                publishedCount++;
            } catch (Exception ex) {
                log.warn("Outbox delivery failed for event {} ({}): {}", event.getId(), event.getEventType(), ex.getMessage());
                event.recordFailure(ex.getMessage(), MAX_RETRIES);
            }
            outboxRepository.save(event);
        }
        return publishedCount;
    }
}