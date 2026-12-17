package com.ecommerce.notification.infrastructure.persistence;

import com.ecommerce.notification.domain.entity.NotificationInboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationInboxRepository extends JpaRepository<NotificationInboxEvent, UUID> {
}