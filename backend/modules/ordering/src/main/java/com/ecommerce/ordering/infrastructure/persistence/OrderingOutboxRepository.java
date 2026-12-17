package com.ecommerce.ordering.infrastructure.persistence;

import com.ecommerce.ordering.domain.entity.OrderingOutboxEvent;
import com.ecommerce.sharedevents.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderingOutboxRepository extends JpaRepository<OrderingOutboxEvent, UUID> {

    List<OrderingOutboxEvent> findTop50ByStatusOrderByOccurredAtAsc(OutboxStatus status);
}